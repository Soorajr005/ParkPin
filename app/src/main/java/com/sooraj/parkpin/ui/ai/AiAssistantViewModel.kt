package com.sooraj.parkpin.ui.ai
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.sooraj.parkpin.data.repository.ParkPinRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val isUser: Boolean
)

data class AiUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            text = "Hi! I'm your ParkPin Assistant. Ask me where you parked, how much timer alert is left, or about your parking history.",
            isUser = false
        )
    ),
    val isLoading: Boolean = false
)

class AiAssistantViewModel(
    private val repository: ParkPinRepository
) : ViewModel() {

    private val _messages = MutableStateFlow(AiUiState().messages)
    private val _isLoading = MutableStateFlow(false)

    val uiState: StateFlow<AiUiState> = combine(_messages, _isLoading) { msgs, loading ->
        AiUiState(messages = msgs, isLoading = loading)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AiUiState())

    private val model = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.5-flash-lite")

    fun sendMessage(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty() || _isLoading.value) return

        _messages.update { it + ChatMessage(text = trimmed, isUser = true) }
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val contextSnapshot = buildParkingContext()
                val fullPrompt = """
                    You are ParkPin AI, a concise, helpful smart parking assistant inside an Android app.
                    Answer the user's question using ONLY the live parking database context below.
                    Be friendly, direct, and highlight floor, slot, landmark notes, or remaining timer clearly.

                    === LIVE PARKPIN DATABASE ===
                    $contextSnapshot
                    =============================

                    User Question: $trimmed
                """.trimIndent()

                val response = model.generateContent(content { text(fullPrompt) })
                val reply = response.text?.trim()
                    ?: "I couldn't generate a response right now. Please try again."

                _messages.update { it + ChatMessage(text = reply, isUser = false) }
            } catch (e: Exception) {
                _messages.update {
                    it + ChatMessage(
                        text = "Unable to reach Gemini right now (${e.localizedMessage ?: "check internet & Firebase setup"}).",
                        isUser = false
                    )
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun buildParkingContext(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val now = System.currentTimeMillis()

        val active = repository.activeSession.first()
        val reminder = repository.activeReminder.first()
        val vehicles = repository.allVehicles.first()
        val history = repository.completedSessions.first().take(10)

        return buildString {
            appendLine("Current Time: ${sdf.format(Date(now))}")
            appendLine("Saved Vehicles: ${if (vehicles.isEmpty()) "None" else vehicles.joinToString { "${it.vehicleName} (${it.vehicleNumber})" }}")
            appendLine()
            if (active != null) {
                val elapsedMins = ((now - active.startTime) / 60_000L).coerceAtLeast(0)
                appendLine("ACTIVE PARKING SESSION:")
                appendLine("- Vehicle: ${active.vehicleSnapshot}")
                appendLine("- Location Name: ${active.parkingName}")
                appendLine("- Coordinates: ${active.latitude}, ${active.longitude}")
                appendLine("- Floor: ${active.floor.ifBlank { "Not specified" }}")
                appendLine("- Slot/Pillar: ${active.slotNumber.ifBlank { "Not specified" }}")
                appendLine("- Notes: ${active.notes.ifBlank { "None" }}")
                appendLine("- Parked Since: ${sdf.format(Date(active.startTime))} ($elapsedMins mins ago)")
            } else {
                appendLine("ACTIVE PARKING SESSION: No vehicle is currently parked.")
            }

            if (reminder != null) {
                val minsLeft = ((reminder.reminderTime - now) / 60_000L)
                appendLine("ACTIVE REMINDER ALERT: Scheduled for ${sdf.format(Date(reminder.reminderTime))} (${if (minsLeft > 0) "$minsLeft mins remaining" else "Due now"})")
            } else {
                appendLine("ACTIVE REMINDER ALERT: None")
            }

            appendLine()
            appendLine("RECENT COMPLETED PARKING HISTORY (Last ${history.size}):")
            if (history.isEmpty()) {
                appendLine("- No past sessions recorded.")
            } else {
                history.forEach { h ->
                    appendLine("- ${h.parkingName} | ${h.vehicleSnapshot} | Floor ${h.floor.ifBlank { "-" }}, Slot ${h.slotNumber.ifBlank { "-" }} | ${sdf.format(Date(h.startTime))}")
                }
            }
        }
    }

    companion object {
        fun provideFactory(repository: ParkPinRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiAssistantViewModel(repository) as T
                }
            }
    }
}