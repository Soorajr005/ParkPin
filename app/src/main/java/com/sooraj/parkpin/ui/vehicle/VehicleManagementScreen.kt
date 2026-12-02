package com.sooraj.parkpin.ui.vehicle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sooraj.parkpin.ParkPinApplication
import com.sooraj.parkpin.data.database.entity.VehicleEntity
import com.sooraj.parkpin.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleManagementScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ParkPinApplication
    val viewModel: VehicleViewModel = viewModel(
        factory = VehicleViewModel.provideFactory(app.repository)
    )

    val vehicles by viewModel.vehicles.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

    Scaffold(
        containerColor = SurfaceBackground,
        topBar = {
            TopAppBar(
                title = { Text("My Vehicles", fontWeight = FontWeight.Bold, color = Midnight) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Midnight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceBackground)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingVehicle = null
                    showDialog = true
                },
                containerColor = VioletPrimary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Vehicle", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        if (vehicles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(VioletContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(34.dp), tint = VioletPrimary)
                    }
                    Text("No vehicles saved yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Midnight)
                    Text(
                        "Add your car, scooter, or motorcycle so ParkPin can link every parking spot to the right vehicle.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(vehicles, key = { it.vehicleId }) { vehicle ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, if (vehicle.isDefault) VioletPrimary.copy(alpha = 0.5f) else BorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(VioletContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (vehicle.vehicleType == "Car") Icons.Default.DirectionsCar else Icons.Default.TwoWheeler,
                                            contentDescription = null,
                                            tint = VioletPrimary
                                        )
                                    }
                                    Column {
                                        Text(vehicle.vehicleName, fontWeight = FontWeight.Bold, color = Midnight)
                                        Text(
                                            "${vehicle.vehicleNumber} · ${vehicle.vehicleColor}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                if (vehicle.isDefault) {
                                    Surface(color = SuccessContainer, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "DEFAULT",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SuccessGreen
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!vehicle.isDefault) {
                                    TextButton(onClick = { viewModel.setDefault(vehicle.vehicleId) }) {
                                        Text("Set Default", color = VioletPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                IconButton(onClick = {
                                    editingVehicle = vehicle
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Midnight)
                                }
                                IconButton(onClick = { viewModel.deleteVehicle(vehicle) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDialog) {
            VehicleFormDialog(
                existingVehicle = editingVehicle,
                onDismiss = { showDialog = false },
                onSave = { name, number, type, color, isDefault ->
                    viewModel.saveVehicle(
                        id = editingVehicle?.vehicleId ?: 0,
                        name = name,
                        number = number,
                        type = type,
                        color = color,
                        isDefault = isDefault
                    )
                    showDialog = false
                }
            )
        }
    }
}

@Composable
private fun VehicleFormDialog(
    existingVehicle: VehicleEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existingVehicle?.vehicleName ?: "") }
    var number by remember { mutableStateOf(existingVehicle?.vehicleNumber ?: "") }
    var type by remember { mutableStateOf(existingVehicle?.vehicleType ?: "Scooter") }
    var color by remember { mutableStateOf(existingVehicle?.vehicleColor ?: "") }
    var isDefault by remember { mutableStateOf(existingVehicle?.isDefault ?: false) }

    val types = listOf("Car", "Bike", "Scooter")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingVehicle == null) "Add Vehicle" else "Edit Vehicle", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Model (e.g. Honda Activa)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Plate Number (e.g. KL 01 AB 1234)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { item ->
                        FilterChip(
                            selected = type == item,
                            onClick = { type = item },
                            label = { Text(item) }
                        )
                    }
                }
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    label = { Text("Color (e.g. Black)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default vehicle")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, number, type, color, isDefault) },
                enabled = name.isNotBlank() && number.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}