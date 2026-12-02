package com.sooraj.parkpin.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sooraj.parkpin.ParkPinApplication
import com.sooraj.parkpin.data.database.entity.ParkingSessionEntity
import com.sooraj.parkpin.ui.home.formatElapsedDuration
import com.sooraj.parkpin.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as ParkPinApplication
    val scope = rememberCoroutineScope()

    val sessions by app.repository.completedSessions.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }

    val filtered = remember(sessions, query) {
        if (query.isBlank()) sessions
        else sessions.filter {
            it.parkingName.contains(query, ignoreCase = true) ||
                    it.vehicleSnapshot.contains(query, ignoreCase = true) ||
                    it.slotNumber.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Parking History",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Midnight
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search by location, vehicle, or slot...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardWhite,
                unfocusedContainerColor = CardWhite
            )
        )

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextSecondary)
                    Text("No parking records found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Midnight)
                    Text("Completed parking sessions will appear here.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.sessionId }) { session ->
                    HistoryCard(
                        session = session,
                        onDelete = { scope.launch { app.repository.deleteSession(session) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(session: ParkingSessionEntity, onDelete: () -> Unit) {
    val dateStr = remember(session.startTime) {
        SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.getDefault()).format(Date(session.startTime))
    }
    val durationStr = remember(session.startTime, session.endTime) {
        formatElapsedDuration((session.endTime ?: session.startTime) - session.startTime)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VioletContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LocalParking, contentDescription = null, tint = VioletPrimary)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(session.parkingName, fontWeight = FontWeight.Bold, color = Midnight)
                    Text(session.vehicleSnapshot, style = MaterialTheme.typography.bodySmall, color = VioletPrimary, fontWeight = FontWeight.SemiBold)
                    Text("$dateStr · Stay: $durationStr", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Record", tint = ErrorRed)
            }
        }
    }
}