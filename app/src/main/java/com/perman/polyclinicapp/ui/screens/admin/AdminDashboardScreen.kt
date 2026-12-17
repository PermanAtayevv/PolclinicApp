package com.perman.polyclinicapp.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.Doctor
import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.ui.components.AppointmentStatusBadge
import com.perman.polyclinicapp.ui.components.DoctorSpecialtyAvatar

@Composable
fun AdminAppointmentsTab(
    appointments: List<Appointment>,
    onConfirm: (Appointment) -> Unit,
    onCancel: (Appointment, String) -> Unit
) {
    var cancellingTarget by remember { mutableStateOf<Appointment?>(null) }

    if (appointments.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Журнал записей пуст", style = MaterialTheme.typography.titleMedium)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(appointments, key = { it.appointmentId }) { app ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${app.dateKey} • ${app.timeSlot}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            AppointmentStatusBadge(status = app.status)
                        }

                        Text("Пациент: ${app.patientName}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Врач: ${app.doctorName} (${app.doctorSpecialty})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (app.status in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                OutlinedButton(
                                    onClick = { cancellingTarget = app },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Отменить") }

                                if (app.status == AppointmentStatus.ACTIVE) {
                                    Button(
                                        onClick = { onConfirm(app) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Подтвердить") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    cancellingTarget?.let { app ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cancellingTarget = null },
            title = { Text("Отмена записи регистратурой") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Причина отмены") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCancel(app, reason)
                    cancellingTarget = null
                }) { Text("Отменить") }
            },
            dismissButton = {
                TextButton(onClick = { cancellingTarget = null }) { Text("Назад") }
            }
        )
    }
}

@Composable
fun AdminDoctorsTab(
    doctors: List<Doctor>,
    onToggleActive: (Doctor, Boolean) -> Unit,
    onSaveDoctor: (Doctor, DoctorSchedule) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(doctors, key = { it.doctorId }) { doc ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DoctorSpecialtyAvatar(specialty = doc.specialty)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${doc.specialty} • Каб. ${doc.roomNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = doc.isActive,
                            onCheckedChange = { onToggleActive(doc, it) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Добавить врача")
        }
    }

    if (showAddDialog) {
        AddDoctorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { doctor, schedule ->
                onSaveDoctor(doctor, schedule)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddDoctorDialog(
    onDismiss: () -> Unit,
    onSave: (Doctor, DoctorSchedule) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("5") }
    var shiftStart by remember { mutableStateOf("09:00") }
    var shiftEnd by remember { mutableStateOf("16:00") }
    var slotMinutes by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый специалист и график") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("ФИО врача") })
                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Специализация") })
                OutlinedTextField(value = roomNumber, onValueChange = { roomNumber = it }, label = { Text("Номер кабинета") })
                OutlinedTextField(
                    value = experience,
                    onValueChange = { experience = it },
                    label = { Text("Стаж (лет)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shiftStart,
                        onValueChange = { shiftStart = it },
                        label = { Text("Начало (ЧЧ:ММ)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shiftEnd,
                        onValueChange = { shiftEnd = it },
                        label = { Text("Конец (ЧЧ:ММ)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = slotMinutes,
                    onValueChange = { slotMinutes = it },
                    label = { Text("Длительность приема (мин)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                enabled = fullName.isNotBlank() && specialty.isNotBlank(),
                onClick = {
                    val doctor = Doctor(
                        fullName = fullName,
                        specialty = specialty,
                        roomNumber = roomNumber,
                        experienceYears = experience.toIntOrNull() ?: 0,
                        isActive = true
                    )
                    val schedule = DoctorSchedule(
                        slotDurationMinutes = slotMinutes.toIntOrNull() ?: 30,
                        shiftStart = shiftStart.ifBlank { "09:00" },
                        shiftEnd = shiftEnd.ifBlank { "16:00" }
                    )
                    onSave(doctor, schedule)
                }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}