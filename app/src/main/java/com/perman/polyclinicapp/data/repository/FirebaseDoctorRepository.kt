package com.perman.polyclinicapp.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.perman.polyclinicapp.domain.model.Doctor
import com.perman.polyclinicapp.domain.model.DoctorSchedule
import com.perman.polyclinicapp.domain.repository.DoctorRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseDoctorRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : DoctorRepository {

    override fun observeDoctors(onlyActive: Boolean): Flow<List<Doctor>> = callbackFlow {
        val query = if (onlyActive) {
            db.collection("doctors").whereEqualTo("isActive", true)
        } else {
            db.collection("doctors")
        }

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snapshot?.documents
                ?.mapNotNull { it.toDoctor() }
                ?.sortedBy { it.fullName }
                ?: emptyList()
            trySend(list)
        }

        awaitClose { registration.remove() }
    }

    override suspend fun getDoctorSchedule(doctorId: String): Result<DoctorSchedule> = runCatching {
        val doc = db.collection("schedules").document(doctorId).get().await()
        if (!doc.exists()) {
            DoctorSchedule(doctorId = doctorId)
        } else {
            @Suppress("UNCHECKED_CAST")
            val workDays = (doc.get("workDays") as? List<Number>)?.map { it.toInt() }
                ?: listOf(1, 2, 3, 4, 5)
            @Suppress("UNCHECKED_CAST")
            val exceptions = (doc.get("exceptions") as? List<String>) ?: emptyList()

            DoctorSchedule(
                doctorId = doctorId,
                slotDurationMinutes = (doc.getLong("slotDurationMinutes") ?: 30L).toInt(),
                workDays = workDays,
                shiftStart = doc.getString("shiftStart") ?: "09:00",
                shiftEnd = doc.getString("shiftEnd") ?: "16:00",
                breakStart = doc.getString("breakStart"),
                breakEnd = doc.getString("breakEnd"),
                exceptions = exceptions
            )
        }
    }

    override suspend fun saveDoctorWithSchedule(
        doctor: Doctor,
        schedule: DoctorSchedule
    ): Result<String> = runCatching {
        val docRef = if (doctor.doctorId.isBlank()) {
            db.collection("doctors").document()
        } else {
            db.collection("doctors").document(doctor.doctorId)
        }
        val finalDoctorId = docRef.id

        val doctorMap = hashMapOf(
            "doctorId" to finalDoctorId,
            "userUid" to doctor.userUid,
            "fullName" to doctor.fullName.trim(),
            "specialty" to doctor.specialty.trim(),
            "experienceYears" to doctor.experienceYears,
            "roomNumber" to doctor.roomNumber.trim(),
            "bio" to doctor.bio.trim(),
            "isActive" to doctor.isActive
        )

        val scheduleMap = hashMapOf(
            "doctorId" to finalDoctorId,
            "slotDurationMinutes" to schedule.slotDurationMinutes,
            "workDays" to schedule.workDays,
            "shiftStart" to schedule.shiftStart,
            "shiftEnd" to schedule.shiftEnd,
            "breakStart" to schedule.breakStart,
            "breakEnd" to schedule.breakEnd,
            "exceptions" to schedule.exceptions
        )

        db.runBatch { batch ->
            batch.set(docRef, doctorMap)
            batch.set(db.collection("schedules").document(finalDoctorId), scheduleMap)
        }.await()

        finalDoctorId
    }

    override suspend fun setDoctorActive(doctorId: String, isActive: Boolean): Result<Unit> = runCatching {
        db.collection("doctors").document(doctorId).update("isActive", isActive).await()
    }

    private fun DocumentSnapshot.toDoctor(): Doctor? {
        if (!exists()) return null
        return Doctor(
            doctorId = getString("doctorId") ?: id,
            userUid = getString("userUid"),
            fullName = getString("fullName") ?: "",
            specialty = getString("specialty") ?: "",
            experienceYears = (getLong("experienceYears") ?: 0L).toInt(),
            roomNumber = getString("roomNumber") ?: "",
            bio = getString("bio") ?: "",
            isActive = getBoolean("isActive") ?: true
        )
    }
}