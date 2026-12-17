package com.perman.polyclinicapp.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.Doctor
import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.domain.repository.AppointmentRepository
import com.perman.polyclinicapp.domain.repository.DoctorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val allAppointments: List<Appointment> = emptyList(),
    val allDoctors: List<Doctor> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class AdminViewModel(
    private val doctorRepository: DoctorRepository,
    private val appointmentRepository: AppointmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appointmentRepository.observeAllAppointments().collect { list ->
                _uiState.update { it.copy(allAppointments = list) }
            }
        }
        viewModelScope.launch {
            doctorRepository.observeDoctors(onlyActive = false).collect { list ->
                _uiState.update { it.copy(allDoctors = list) }
            }
        }
    }

    fun confirmAppointment(appointment: Appointment) {
        viewModelScope.launch {
            appointmentRepository.updateStatus(
                appointment = appointment,
                targetStatus = AppointmentStatus.CONFIRMED,
                actorRole = UserRole.ADMIN
            ).onSuccess {
                _uiState.update { it.copy(statusMessage = "Запись подтверждена") }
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
                actorRole = UserRole.ADMIN,
                cancelReason = reason.ifBlank { "Отменено регистратурой" }
            ).onSuccess {
                _uiState.update { it.copy(statusMessage = "Запись отменена, слот освобожден") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun saveDoctorWithSchedule(doctor: Doctor, schedule: DoctorSchedule) {
        viewModelScope.launch {
            doctorRepository.saveDoctorWithSchedule(doctor, schedule)
                .onSuccess {
                    _uiState.update { it.copy(statusMessage = "Данные специалиста и график сохранены") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
        }
    }

    fun toggleDoctorActive(doctor: Doctor, active: Boolean) {
        viewModelScope.launch {
            doctorRepository.setDoctorActive(doctor.doctorId, active)
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message) } }
        }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}