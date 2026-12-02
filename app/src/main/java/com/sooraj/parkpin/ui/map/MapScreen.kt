package com.sooraj.parkpin.ui.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.preference.PreferenceManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sooraj.parkpin.ParkPinApplication
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import com.sooraj.parkpin.location.LocationHelper
import com.sooraj.parkpin.ui.theme.*
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as ParkPinApplication
    val viewModel: MapViewModel = viewModel(
        factory = MapViewModel.provideFactory(app.repository, LocationHelper(context))
    )

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val state by viewModel.uiState.collectAsState()
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showSaveSheet by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            viewModel.refreshCurrentLocation()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.refreshCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val targetPoint = remember(state.activeSession, state.currentLocation) {
        state.activeSession?.let { GeoPoint(it.latitude, it.longitude) }
            ?: state.currentLocation?.let { GeoPoint(it.latitude, it.longitude) }
            ?: GeoPoint(31.2554, 75.7049)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(17.5)
                    controller.setCenter(targetPoint)

                    if (hasLocationPermission) {
                        val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this).apply {
                            enableMyLocation()
                        }
                        overlays.add(locationOverlay)
                    }
                }
            },
            update = { mapView ->
                mapView.controller.animateTo(targetPoint)
                mapView.overlays.removeAll { it is Marker }

                state.activeSession?.let { parked ->
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(parked.latitude, parked.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = parked.parkingName
                        snippet = "${parked.vehicleSnapshot} · Floor ${parked.floor} Slot ${parked.slotNumber}"
                    }
                    mapView.overlays.add(marker)
                }
                mapView.invalidate()
            }
        )

        // Top Floating Status Pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Midnight.copy(alpha = 0.94f),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (state.activeSession != null) SuccessGreen else VioletPrimary)
                    )
                    Column {
                        Text(
                            text = if (state.activeSession != null) "Vehicle Pinned" else "GPS Ready",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = state.distanceToVehicleText
                                ?: state.detectedPlaceName
                                ?: state.currentLocation?.let {
                                    String.format(Locale.getDefault(), "%.5f, %.5f", it.latitude, it.longitude)
                                }
                                ?: "Fetching GPS coordinates...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                IconButton(onClick = {
                    if (hasLocationPermission) viewModel.refreshCurrentLocation()
                    else permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                }) {
                    if (state.isFetchingLocation) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = "Refresh GPS", tint = Color.White)
                    }
                }
            }
        }

        // Bottom Action Card
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val active = state.activeSession
                if (active != null) {
                    Text(
                        text = active.parkingName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Midnight
                    )
                    Text(
                        text = buildString {
                            append(active.vehicleSnapshot)
                            if (active.floor.isNotBlank()) append(" · Floor ${active.floor}")
                            if (active.slotNumber.isNotBlank()) append(", Slot ${active.slotNumber}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (active.notes.isNotBlank()) {
                        Text("Note: ${active.notes}", style = MaterialTheme.typography.bodySmall, color = VioletPrimary)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val uri = Uri.parse("google.navigation:q=${active.latitude},${active.longitude}&mode=w")
                                val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                                    setPackage("com.google.android.apps.maps")
                                }
                                if (mapIntent.resolveActivity(context.packageManager) != null) {
                                    context.startActivity(mapIntent)
                                } else {
                                    val geoUri = Uri.parse("geo:${active.latitude},${active.longitude}?q=${active.latitude},${active.longitude}(${Uri.encode(active.parkingName)})")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                                }
                            },
                            modifier = Modifier.weight(1.2f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                        ) {
                            Icon(Icons.Default.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Walk to Vehicle", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { viewModel.markRetrieved(context) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text("Retrieved", color = Midnight, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Text(
                        text = "Save Current Parking Spot",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Midnight
                    )
                    Text(
                        text = "Pin your exact GPS coordinates with floor, pillar, or slot details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = {
                            if (!hasLocationPermission) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                            } else {
                                if (state.currentLocation == null) viewModel.refreshCurrentLocation()
                                showSaveSheet = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
                    ) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pin This Location", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (showSaveSheet) {
            SaveParkingBottomSheet(
                vehicles = state.vehicles,
                defaultPlaceName = state.detectedPlaceName ?: "",
                hasGpsFix = state.currentLocation != null,
                onDismiss = { showSaveSheet = false },
                onSave = { vehicle, name, floor, slot, notes, reminderMins ->
                    if (reminderMins != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val notifGranted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!notifGranted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    viewModel.saveParkingSpot(context, vehicle, name, floor, slot, notes, reminderMins)
                    showSaveSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveParkingBottomSheet(
    vehicles: List<VehicleEntity>,
    defaultPlaceName: String,
    hasGpsFix: Boolean,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity?, String, String, String, String, Int?) -> Unit
) {
    var selectedVehicle by remember(vehicles) {
        mutableStateOf(vehicles.firstOrNull { it.isDefault } ?: vehicles.firstOrNull())
    }
    var parkingName by remember(defaultPlaceName) { mutableStateOf(defaultPlaceName) }
    var floor by remember { mutableStateOf("") }
    var slot by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var selectedReminderMins by remember { mutableStateOf<Int?>(30) }
    var isCustomTimer by remember { mutableStateOf(false) }
    var customMinsInput by remember { mutableStateOf("1") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetOptions = listOf(
        null to "Off",
        15 to "15m",
        30 to "30m",
        60 to "1h",
        120 to "2h"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Parking Details",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Midnight
            )

            if (vehicles.isNotEmpty()) {
                Text("Select Vehicle", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    vehicles.forEach { v ->
                        FilterChip(
                            selected = selectedVehicle?.vehicleId == v.vehicleId,
                            onClick = { selectedVehicle = v },
                            label = { Text(v.vehicleName) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = parkingName,
                onValueChange = { parkingName = it },
                label = { Text("Location Name (e.g. Lulu Mall, Block 34)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = floor,
                    onValueChange = { floor = it },
                    label = { Text("Floor / Level (e.g. B2)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = slot,
                    onValueChange = { slot = it },
                    label = { Text("Slot / Pillar (e.g. A-14)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Optional Notes (e.g. Near elevator 2)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Set Parking Alert", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetOptions.forEach { (mins, label) ->
                    FilterChip(
                        selected = !isCustomTimer && selectedReminderMins == mins,
                        onClick = {
                            isCustomTimer = false
                            selectedReminderMins = mins
                        },
                        label = { Text(label) }
                    )
                }
                FilterChip(
                    selected = isCustomTimer,
                    onClick = { isCustomTimer = true },
                    label = { Text("Custom") }
                )
            }

            if (isCustomTimer) {
                OutlinedTextField(
                    value = customMinsInput,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 4) {
                            customMinsInput = input
                        }
                    },
                    label = { Text("Alert After (Minutes)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            val finalReminderMins = if (isCustomTimer) {
                customMinsInput.toIntOrNull()?.takeIf { it > 0 }
            } else {
                selectedReminderMins
            }

            Button(
                onClick = { onSave(selectedVehicle, parkingName, floor, slot, notes, finalReminderMins) },
                enabled = hasGpsFix,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
            ) {
                Text(
                    text = if (hasGpsFix) "Save Parking Pin" else "Waiting for GPS Fix...",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}