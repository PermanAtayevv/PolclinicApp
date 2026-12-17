package com.perman.polyclinicapp.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.perman.polyclinicapp.core.common.SlotAlreadyTakenException
import com.perman.polyclinicapp.domain.model.Appointment
import com.perman.polyclinicapp.domain.model.AppointmentStatus
import com.perman.polyclinicapp.domain.model.MedicalReport
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.domain.repository.AppointmentRepository
import com.perman.polyclinicapp.domain.usecase.AppointmentStateMachine
import java.util.Date
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseAppointmentRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AppointmentRepository {

    override fun observePatientAppointments(patientId: String): Flow<List<Appointment>> = callbackFlow {
        val registration = db.collection("appointments")
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toAppointment() }
                    ?.sortedByDescending { it.appointmentDateTimeMillis }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeDoctorAppointments(
        doctorId: String,
        dateKey: String?
    ): Flow<List<Appointment>> = callbackFlow {
        var query = db.collection("appointments")
            .whereEqualTo("doctorId", doctorId)
        if (!dateKey.isNullOrBlank()) {
            query = query.whereEqualTo("dateKey", dateKey)
        }

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snapshot?.documents
                ?.mapNotNull { it.toAppointment() }
                ?.sortedBy { it.appointmentDateTimeMillis }
                ?: emptyList()
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    override fun observeAllAppointments(): Flow<List<Appointment>> = callbackFlow {
        val registration = db.collection("appointments")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toAppointment() }
                    ?.sortedByDescending { it.appointmentDateTimeMillis }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    override fun observeBookedSlots(doctorId: String, dateKey: String): Flow<Set<String>> = callbackFlow {
        val registration = db.collection("slot_locks")
            .whereEqualTo("doctorId", doctorId)
            .whereEqualTo("dateKey", dateKey)
            .whereEqualTo("status", "active")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptySet())
                    return@addSnapshotListener
                }
                val times = snapshot?.documents
                    ?.mapNotNull { it.getString("timeSlot") }
                    ?.toSet()
                    ?: emptySet()
                trySend(times)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun bookAppointmentTransactional(appointment: Appointment): Result<String> = runCatching {
        val lockRef = db.collection("slot_locks").document(appointment.slotId)
        val appRef = db.collection("appointments").document()
        val newAppointmentId = appRef.id
        val now = Timestamp.now()

        db.runTransaction { transaction ->
            // 1. Чтение текущего состояния блокировки внутри транзакции
            val lockSnap = transaction.get(lockRef)
            if (lockSnap.exists() && lockSnap.getString("status") == "active") {
                throw SlotAlreadyTakenException()
            }

            // 2. Атомарная запись блокировки слота
            val lockData = hashMapOf(
                "slotId" to appointment.slotId,
                "doctorId" to appointment.doctorId,
                "dateKey" to appointment.dateKey,
                "timeSlot" to appointment.timeSlot,
                "patientId" to appointment.patientId,
                "appointmentId" to newAppointmentId,
                "status" to "active"
            )

            // 3. Атомарное создание документа талона
            val appData = hashMapOf(
                "appointmentId" to newAppointmentId,
                "slotId" to appointment.slotId,
                "patientId" to appointment.patientId,
                "patientName" to appointment.patientName,
                "doctorId" to appointment.doctorId,
                "doctorName" to appointment.doctorName,
                "doctorSpecialty" to appointment.doctorSpecialty,
                "roomNumber" to appointment.roomNumber,
                "appointmentDateTime" to Timestamp(Date(appointment.appointmentDateTimeMillis)),
                "dateKey" to appointment.dateKey,
                "timeSlot" to appointment.timeSlot,
                "symptoms" to appointment.symptoms.trim(),
                "status" to AppointmentStatus.ACTIVE.value,
                "cancelReason" to null,
                "medicalReport" to null,
                "reminder2hSent" to false,
                "createdAt" to now,
                "updatedAt" to now
            )

            transaction.set(lockRef, lockData)
            transaction.set(appRef, appData)
            newAppointmentId
        }.await()
    }

    override suspend fun updateStatus(
        appointment: Appointment,
        targetStatus: AppointmentStatus,
        actorRole: UserRole,
        cancelReason: String?,
        medicalReport: MedicalReport?
    ): Result<Unit> = runCatching {
        // Проверка допустимости перехода по конечному автомату
        AppointmentStateMachine.validateTransition(appointment.status, targetStatus, actorRole)

        val appRef = db.collection("appointments").document(appointment.appointmentId)
        val lockRef = db.collection("slot_locks").document(appointment.slotId)
        val now = Timestamp.now()

        db.runTransaction { transaction ->
            val lockSnap = if (targetStatus == AppointmentStatus.CANCELLED && appointment.slotId.isNotBlank()) {
                transaction.get(lockRef)
            } else {
                null
            }

            val updates = mutableMapOf<String, Any?>(
                "status" to targetStatus.value,
                "updatedAt" to now
            )

            if (targetStatus == AppointmentStatus.CANCELLED && !cancelReason.isNullOrBlank()) {
                updates["cancelReason"] = cancelReason.trim()
            }

            if (targetStatus == AppointmentStatus.COMPLETED && medicalReport != null) {
                updates["medicalReport"] = hashMapOf(
                    "complaintsAnamnesis" to medicalReport.complaintsAnamnesis.trim(),
                    "diagnosis" to medicalReport.diagnosis.trim(),
                    "prescriptions" to medicalReport.prescriptions.trim(),
                    "recommendations" to medicalReport.recommendations.trim(),
                    "completedAt" to now
                )
            }

            transaction.update(appRef, updates)

            // При отмене записи освобождаем временной слот для других пациентов
            if (lockSnap != null && lockSnap.exists()) {
                transaction.update(lockRef, "status", "cancelled")
            }
        }.await()
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toAppointment(): Appointment? {
        if (!exists()) return null
        val reportMap = get("medicalReport") as? Map<String, Any?>
        val report = reportMap?.let {
            MedicalReport(
                complaintsAnamnesis = it["complaintsAnamnesis"] as? String ?: "",
                diagnosis = it["diagnosis"] as? String ?: "",
                prescriptions = it["prescriptions"] as? String ?: "",
                recommendations = it["recommendations"] as? String ?: "",
                completedAtMillis = (it["completedAt"] as? Timestamp)?.toDate()?.time ?: 0L
            )
        }

        return Appointment(
            appointmentId = getString("appointmentId") ?: id,
            slotId = getString("slotId") ?: "",
            patientId = getString("patientId") ?: "",
            patientName = getString("patientName") ?: "",
            doctorId = getString("doctorId") ?: "",
            doctorName = getString("doctorName") ?: "",
            doctorSpecialty = getString("doctorSpecialty") ?: "",
            roomNumber = getString("roomNumber") ?: "",
            appointmentDateTimeMillis = getTimestamp("appointmentDateTime")?.toDate()?.time ?: 0L,
            dateKey = getString("dateKey") ?: "",
            timeSlot = getString("timeSlot") ?: "",
            symptoms = getString("symptoms") ?: "",
            status = AppointmentStatus.fromString(getString("status")),
            cancelReason = getString("cancelReason"),
            medicalReport = report
        )
    }
}