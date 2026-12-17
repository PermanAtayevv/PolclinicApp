package com.perman.polyclinicapp.domain.repository

import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.Doctor
import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.domain.model.MedicalReport
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUserId: String?
    fun observeCurrentUserProfile(): Flow<UserProfile?>
    suspend fun login(email: String, password: String): Result<UserProfile>
    suspend fun registerPatient(email: String, password: String, fullName: String, phone: String?): Result<UserProfile>
    suspend fun updateProfile(fullName: String, phone: String?): Result<Unit>
    suspend fun updateFcmToken(token: String): Result<Unit>
    fun logout()
}

interface DoctorRepository {
    fun observeDoctors(onlyActive: Boolean = true): Flow<List<Doctor>>
    suspend fun getDoctorSchedule(doctorId: String): Result<DoctorSchedule>
    suspend fun saveDoctorWithSchedule(doctor: Doctor, schedule: DoctorSchedule): Result<String>
    suspend fun setDoctorActive(doctorId: String, isActive: Boolean): Result<Unit>
}

interface AppointmentRepository {
    fun observePatientAppointments(patientId: String): Flow<List<Appointment>>
    fun observeDoctorAppointments(doctorId: String, dateKey: String? = null): Flow<List<Appointment>>
    fun observeAllAppointments(): Flow<List<Appointment>>
    fun observeBookedSlots(doctorId: String, dateKey: String): Flow<Set<String>>

    suspend fun bookAppointmentTransactional(appointment: Appointment): Result<String>
    suspend fun updateStatus(
        appointment: Appointment,
        targetStatus: AppointmentStatus,
        actorRole: UserRole,
        cancelReason: String? = null,
        medicalReport: MedicalReport? = null
    ): Result<Unit>
}