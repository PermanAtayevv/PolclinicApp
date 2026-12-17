package com.perman.polyclinicapp.domain.model

enum class UserRole(val value: String) {
    PATIENT("patient"),
    DOCTOR("doctor"),
    ADMIN("admin");

    companion object {
        fun fromString(raw: String?): UserRole =
            entries.find { it.value.equals(raw, ignoreCase = true) } ?: PATIENT
    }
}

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val fullName: String = "",
    val phone: String? = null,
    val role: UserRole = UserRole.PATIENT,
    val doctorId: String? = null,
    val fcmToken: String? = null
)

data class Doctor(
    val doctorId: String = "",
    val userUid: String? = null,
    val fullName: String = "",
    val specialty: String = "",
    val experienceYears: Int = 0,
    val roomNumber: String = "",
    val bio: String = "",
    val isActive: Boolean = true
)

data class DoctorSchedule(
    val doctorId: String = "",
    val slotDurationMinutes: Int = 30,
    val workDays: List<Int> = listOf(1, 2, 3, 4, 5), // 1 = Пн ... 7 = Вс (ISO-8601)
    val shiftStart: String = "09:00",
    val shiftEnd: String = "16:00",
    val breakStart: String? = "13:00",
    val breakEnd: String? = "13:30",
    val exceptions: List<String> = emptyList() // Формат "yyyy-MM-dd"
)

data class TimeSlot(
    val slotId: String,
    val timeText: String,       // "09:30"
    val startEpochMillis: Long,
    val isBooked: Boolean,
    val isPast: Boolean
) {
    val isAvailable: Boolean get() = !isBooked && !isPast
}

enum class AppointmentStatus(val value: String, val displayTitle: String) {
    ACTIVE("active", "Активна"),
    CONFIRMED("confirmed", "Подтверждена"),
    COMPLETED("completed", "Завершена"),
    CANCELLED("cancelled", "Отменена");

    companion object {
        fun fromString(raw: String?): AppointmentStatus =
            entries.find { it.value.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

data class MedicalReport(
    val complaintsAnamnesis: String = "",
    val diagnosis: String = "",
    val prescriptions: String = "",
    val recommendations: String = "",
    val completedAtMillis: Long = 0L
)

data class Appointment(
    val appointmentId: String = "",
    val slotId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val doctorSpecialty: String = "",
    val roomNumber: String = "",
    val appointmentDateTimeMillis: Long = 0L,
    val dateKey: String = "",   // "yyyy-MM-dd"
    val timeSlot: String = "",  // "HH:mm"
    val symptoms: String = "",
    val status: AppointmentStatus = AppointmentStatus.ACTIVE,
    val cancelReason: String? = null,
    val medicalReport: MedicalReport? = null
)