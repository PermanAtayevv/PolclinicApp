package com.perman.polyclinicapp.ui.screens.patient

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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

@Composable
fun MyAppointmentsScreen(
    appointments: List<Appointment>,
    onCancelAppointment: (Appointment) -> Unit
) {
    var selectedFilter by rememberSaveable { mutableIntStateOf(0) } // 0 = Предстоящие, 1 = История

    val filtered = remember(appointments, selectedFilter) {
        if (selectedFilter == 0) {
            appointments.filter { it.status in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED) }
        } else {
            appointments.filter { it.status in setOf(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            listOf("Предстоящие", "Архив и ЭМК").forEachIndexed { index, title ->
                SegmentedButton(
                    selected = selectedFilter == index,
                    onClick = { selectedFilter = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                ) {
                    Text(title)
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
                    text = if (selectedFilter == 0) "У вас нет активных записей" else "История посещений пуста",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(filtered, key = { it.appointmentId }) { item ->
                    PatientAppointmentCard(
                        appointment = item,
                        onCancel = { onCancelAppointment(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PatientAppointmentCard(
    appointment: Appointment,
    onCancel: () -> Unit
) {
    var reportExpanded by rememberSaveable { mutableStateOf(false) }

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
                    text = "${appointment.dateKey} • ${appointment.timeSlot}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                AppointmentStatusBadge(status = appointment.status)
            }

            Text(text = appointment.doctorName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${appointment.doctorSpecialty} • Кабинет ${appointment.roomNumber}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (appointment.symptoms.isNotBlank()) {
                Text(
                    text = "Жалобы: ${appointment.symptoms}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!appointment.cancelReason.isNullOrBlank()) {
                Text(
                    text = "Причина отмены: ${appointment.cancelReason}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Кнопка отмены для активных/подтвержденных записей
            if (appointment.status in setOf(AppointmentStatus.ACTIVE, AppointmentStatus.CONFIRMED)) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Отменить запись")
                }
            }

            // Кнопка и блок электронного медицинского заключения для завершенных приемов
            if (appointment.status == AppointmentStatus.COMPLETED && appointment.medicalReport != null) {
                TextButton(
                    onClick = { reportExpanded = !reportExpanded },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(if (reportExpanded) "Скрыть протокол осмотра" else "Протокол осмотра врача")
                }

                AnimatedVisibility(
                    visible = reportExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val report = appointment.medicalReport
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HorizontalDivider()
                        Spacer(Modifier.height(2.dp))
                        Text("Диагноз: ${report.diagnosis}", style = MaterialTheme.typography.titleMedium)
                        if (report.complaintsAnamnesis.isNotBlank()) {
                            Text("Анамнез: ${report.complaintsAnamnesis}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (report.prescriptions.isNotBlank()) {
                            Text("Назначения: ${report.prescriptions}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (report.recommendations.isNotBlank()) {
                            Text("Рекомендации: ${report.recommendations}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}