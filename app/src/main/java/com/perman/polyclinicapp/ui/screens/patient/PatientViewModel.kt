package com.perman.polyclinicapp.ui.screens.patient

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.Doctor
import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.domain.model.TimeSlot
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.domain.repository.AppointmentRepository
import com.perman.polyclinicapp.domain.repository.DoctorRepository
import com.perman.polyclinicapp.domain.usecase.ScheduleSlotGenerator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PatientUiState(
    val doctors: List<Doctor> = emptyList(),
    val searchQuery: String = "",
    val selectedSpecialty: String? = null,
    val appointments: List<Appointment> = emptyList(),
    // Состояние экрана записи к выбранному врачу
    val selectedDoctor: Doctor? = null,
    val doctorSchedule: DoctorSchedule? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val timeSlots: List<TimeSlot> = emptyList(),
    val selectedSlot: TimeSlot? = null,
    val isBookingInProgress: Boolean = false,
    val bookingSuccessMessage: String? = null,
    val errorMessage: String? = null
) {
    val specialties: List<String>
        get() = doctors.map { it.specialty }.filter { it.isNotBlank() }.distinct().sorted()

    val filteredDoctors: List<Doctor>
        get() = doctors.filter { doc ->
            val matchesSpecialty = selectedSpecialty == null ||
                    doc.specialty.equals(selectedSpecialty, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                    doc.fullName.contains(searchQuery, ignoreCase = true) ||
                    doc.specialty.contains(searchQuery, ignoreCase = true)
            matchesSpecialty && matchesQuery
        }
}

class PatientViewModel(
    private val currentUser: UserProfile,
    private val doctorRepository: DoctorRepository,
    private val appointmentRepository: AppointmentRepository,
    private val slotGenerator: ScheduleSlotGenerator = ScheduleSlotGenerator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PatientUiState())
    val uiState: StateFlow<PatientUiState> = _uiState.asStateFlow()

    private var slotsObserverJob: Job? = null

    init {
        viewModelScope.launch {
            doctorRepository.observeDoctors(onlyActive = true).collect { list ->
                _uiState.update { it.copy(doctors = list) }
            }
        }
        viewModelScope.launch {
            appointmentRepository.observePatientAppointments(currentUser.uid).collect { list ->
                _uiState.update { it.copy(appointments = list) }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectSpecialtyFilter(specialty: String?) {
        _uiState.update {
            it.copy(selectedSpecialty = if (it.selectedSpecialty == specialty) null else specialty)
        }
    }

    fun startBookingForDoctor(doctor: Doctor) {
        val today = LocalDate.now()
        _uiState.update {
            it.copy(
                selectedDoctor = doctor,
                selectedDate = today,
                selectedSlot = null,
                timeSlots = emptyList(),
                errorMessage = null,
                bookingSuccessMessage = null
            )
        }
        viewModelScope.launch {
            val schedule = doctorRepository.getDoctorSchedule(doctor.doctorId)
                .getOrDefault(DoctorSchedule(doctorId = doctor.doctorId))
            _uiState.update { it.copy(doctorSchedule = schedule) }
            observeSlotsForDate(doctor.doctorId, schedule, today)
        }
    }

    fun selectBookingDate(date: LocalDate) {
        val doctor = _uiState.value.selectedDoctor ?: return
        val schedule = _uiState.value.doctorSchedule ?: return
        _uiState.update { it.copy(selectedDate = date, selectedSlot = null) }
        observeSlotsForDate(doctor.doctorId, schedule, date)
    }

    private fun observeSlotsForDate(doctorId: String, schedule: DoctorSchedule, date: LocalDate) {
        slotsObserverJob?.cancel()
        val dateKey = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

        slotsObserverJob = viewModelScope.launch {
            appointmentRepository.observeBookedSlots(doctorId, dateKey).collect { bookedTimes ->
                val generated = slotGenerator.generateSlots(
                    schedule = schedule,
                    date = date,
                    bookedTimeSlots = bookedTimes
                )
                _uiState.update { state ->
                    // Если выбранный пользователем слот только что заняли, сбрасываем выбор
                    val stillValidSlot = state.selectedSlot?.let { sel ->
                        generated.find { it.slotId == sel.slotId && it.isAvailable }
                    }
                    state.copy(timeSlots = generated, selectedSlot = stillValidSlot)
                }
            }
        }
    }

    fun selectTimeSlot(slot: TimeSlot) {
        if (slot.isAvailable) {
            _uiState.update { it.copy(selectedSlot = slot, errorMessage = null) }
        }
    }

    fun confirmBooking(symptoms: String) {
        val state = _uiState.value
        val doctor = state.selectedDoctor ?: return
        val slot = state.selectedSlot ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isBookingInProgress = true, errorMessage = null) }

            val appointment = Appointment(
                slotId = slot.slotId,
                patientId = currentUser.uid,
                patientName = currentUser.fullName.ifBlank { currentUser.email },
                doctorId = doctor.doctorId,
                doctorName = doctor.fullName,
                doctorSpecialty = doctor.specialty,
                roomNumber = doctor.roomNumber,
                appointmentDateTimeMillis = slot.startEpochMillis,
                dateKey = state.selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                timeSlot = slot.timeText,
                symptoms = symptoms
            )

            appointmentRepository.bookAppointmentTransactional(appointment)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBookingInProgress = false,
                            selectedSlot = null,
                            bookingSuccessMessage = "Талон успешно оформлен на ${slot.timeText}!"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBookingInProgress = false,
                            errorMessage = err.message ?: "Не удалось забронировать время"
                        )
                    }
                }
        }
    }

    fun cancelAppointment(appointment: Appointment) {
        viewModelScope.launch {
            appointmentRepository.updateStatus(
                appointment = appointment,
                targetStatus = AppointmentStatus.CANCELLED,
                actorRole = UserRole.PATIENT,
                cancelReason = "Отменено пациентом"
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message) }
            }
        }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(errorMessage = null, bookingSuccessMessage = null) }
    }
}