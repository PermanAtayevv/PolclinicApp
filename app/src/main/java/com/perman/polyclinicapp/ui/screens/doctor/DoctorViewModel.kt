package com.perman.polyclinicapp.ui.screens.doctor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.MedicalReport
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.domain.repository.AppointmentRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DoctorDashboardUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val appointments: List<Appointment> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class DoctorViewModel(
    private val doctorId: String,
    private val appointmentRepository: AppointmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DoctorDashboardUiState())
    val uiState: StateFlow<DoctorDashboardUiState> = _uiState.asStateFlow()

    private var observerJob: Job? = null

    init {
        observeDate(LocalDate.now())
    }

    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
        observeDate(date)
    }

    private fun observeDate(date: LocalDate) {
        observerJob?.cancel()
        val dateKey = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        observerJob = viewModelScope.launch {
            appointmentRepository.observeDoctorAppointments(doctorId, dateKey).collect { list ->
                _uiState.update { it.copy(appointments = list) }
            }
        }
    }

    fun completeAppointment(
        appointment: Appointment,
        anamnesis: String,
        diagnosis: String,
        prescriptions: String,
        recommendations: String
    ) {
        if (diagnosis.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Укажите установленный диагноз для закрытия протокола") }
            return
        }
        viewModelScope.launch {
            val report = MedicalReport(
                complaintsAnamnesis = anamnesis,
                diagnosis = diagnosis,
                prescriptions = prescriptions,
                recommendations = recommendations,
                completedAtMillis = System.currentTimeMillis()
            )
            appointmentRepository.updateStatus(
                appointment = appointment,
                targetStatus = AppointmentStatus.COMPLETED,
                actorRole = UserRole.DOCTOR,
                medicalReport = report
            ).onSuccess {
                _uiState.update { it.copy(statusMessage = "Прием завершен, протокол сохранен в ЭМК") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun cancelAppointment(appointment: Appointment, reason: String) {
        viewModelScope.launch {
            appointmentRepository.updateStatus(
                appointment = appointment,
                targetStatus = AppointmentStatus.CANCELLED,
                actorRole = UserRole.DOCTOR,
                cancelReason = reason.ifBlank { "Отменено врачом" }
            ).onSuccess {
                _uiState.update { it.copy(statusMessage = "Прием отменен, пациент получит уведомление") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}