package com.perman.polyclinicapp.ui.screens.doctor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.ui.components.AppointmentStatusBadge
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DoctorDashboardScreen(
    state: DoctorDashboardUiState,
    onDateSelect: (LocalDate) -> Unit,
    onCompleteAppointment: (Appointment, String, String, String, String) -> Unit,
    onCancelAppointment: (Appointment, String) -> Unit
) {
    var filterTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Ожидают, 1 = Завершены, 2 = Все
    var completingAppointment by remember { mutableStateOf<Appointment?>(null) }
    var cancellingAppointment by remember { mutableStateOf<Appointment?>(null) }

    val next14Days = remember { (0L until 14L).map { LocalDate.now().plusDays(it) } }

    val filtered = remember(state.appointments, filterTab) {
        when (filterTab) {
            0 -> state.appointments.filter { it.status in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED) }
            1 -> state.appointments.filter { it.status == AppointmentStatus.COMPLETED }
            else -> state.appointments
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Лента выбора даты на 14 дней
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp)
        ) {
            items(next14Days) { date ->
                val isSelected = date == state.selectedDate
                val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru")).uppercase()
                Surface(
                    modifier = Modifier
                        .width(60.dp)
                        .clickable { onDateSelect(date) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) else null
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Ожидают", "Завершены", "Все").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = filterTab == idx,
                    onClick = { filterTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                ) {
                    Text(label)
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "На выбранную дату записей нет",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(filtered, key = { it.appointmentId }) { app ->
                    DoctorAppointmentCard(
                        appointment = app,
                        onOpenReport = { completingAppointment = app },
                        onCancel = { cancellingAppointment = app }
                    )
                }
            }
        }
    }

    // Диалог заполнения электронного протокола осмотра
    completingAppointment?.let { app ->
        MedicalReportDialog(
            appointment = app,
            onDismiss = { completingAppointment = null },
            onSave = { anamnesis, diagnosis, prescriptions, recommendations ->
                onCompleteAppointment(app, anamnesis, diagnosis, prescriptions, recommendations)
                completingAppointment = null
            }
        )
    }

    // Диалог отмены приема врачом
    cancellingAppointment?.let { app ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cancellingAppointment = null },
            title = { Text("Отмена приема") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Причина отмены для пациента") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCancelAppointment(app, reason)
                    cancellingAppointment = null
                }) { Text("Отменить прием") }
            },
            dismissButton = {
                TextButton(onClick = { cancellingAppointment = null }) { Text("Назад") }
            }
        )
    }
}

@Composable
private fun DoctorAppointmentCard(
    appointment: Appointment,
    onOpenReport: () -> Unit,
    onCancel: () -> Unit
) {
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
                    text = appointment.timeSlot,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                AppointmentStatusBadge(status = appointment.status)
            }

            Text(text = appointment.patientName, style = MaterialTheme.typography.titleMedium)

            if (appointment.symptoms.isNotBlank()) {
                Text(
                    text = "Жалобы пациента: ${appointment.symptoms}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (appointment.status in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(12.dp)) {
                        Text("Отменить")
                    }
                    Button(onClick = onOpenReport, shape = RoundedCornerShape(12.dp)) {
                        Text("Провести прием")
                    }
                }
            } else if (appointment.medicalReport != null) {
                Text(
                    text = "Диагноз: ${appointment.medicalReport.diagnosis}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MedicalReportDialog(
    appointment: Appointment,
    onDismiss: () -> Unit,
    onSave: (anamnesis: String, diagnosis: String, prescriptions: String, recommendations: String) -> Unit
) {
    var anamnesis by remember { mutableStateOf(appointment.symptoms) }
    var diagnosis by remember { mutableStateOf("") }
    var prescriptions by remember { mutableStateOf("") }
    var recommendations by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Протокол осмотра: ${appointment.patientName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = anamnesis,
                    onValueChange = { anamnesis = it },
                    label = { Text("Жалобы и анамнез") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Диагноз (обязательно)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prescriptions,
                    onValueChange = { prescriptions = it },
                    label = { Text("Назначения") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recommendations,
                    onValueChange = { recommendations = it },
                    label = { Text("Рекомендации") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(anamnesis, diagnosis, prescriptions, recommendations) },
                enabled = diagnosis.isNotBlank()
            ) {
                Text("Завершить прием")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}