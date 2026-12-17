package com.perman.polyclinicapp.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.perman.polyclinicapp.domain.model.UserProfile
import com.perman.polyclinicapp.domain.model.UserRole
import com.perman.polyclinicapp.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AuthRepository {

    override val currentUserId: String?
        get() = auth.currentUser?.uid

    override fun observeCurrentUserProfile(): Flow<UserProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val registration = db.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toUserProfile())
            }

        awaitClose { registration.remove() }
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> = runCatching {
        val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: error("Не удалось получить UID пользователя")
        val doc = db.collection("users").document(uid).get().await()
        doc.toUserProfile() ?: UserProfile(uid = uid, email = email.trim(), role = UserRole.PATIENT)
    }

    override suspend fun registerPatient(
        email: String,
        password: String,
        fullName: String,
        phone: String?
    ): Result<UserProfile> = runCatching {
        val cleanEmail = email.trim()
        val cleanName = fullName.trim()
        val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = authResult.user?.uid ?: error("Ошибка создания учетной записи")

        val userMap = hashMapOf(
            "uid" to uid,
            "email" to cleanEmail,
            "fullName" to cleanName,
            "phone" to phone?.trim()?.takeIf { it.isNotEmpty() },
            "role" to UserRole.PATIENT.value,
            "doctorId" to null,
            "fcmToken" to null,
            "createdAt" to Timestamp.now()
        )

        db.collection("users").document(uid).set(userMap).await()

        UserProfile(
            uid = uid,
            email = cleanEmail,
            fullName = cleanName,
            phone = phone?.trim(),
            role = UserRole.PATIENT
        )
    }

    override suspend fun updateProfile(fullName: String, phone: String?): Result<Unit> = runCatching {
        val uid = currentUserId ?: error("Пользователь не авторизован")
        db.collection("users").document(uid).update(
            mapOf(
                "fullName" to fullName.trim(),
                "phone" to phone?.trim()?.takeIf { it.isNotEmpty() }
            )
        ).await()
    }

    override suspend fun updateFcmToken(token: String): Result<Unit> = runCatching {
        val uid = currentUserId ?: return@runCatching
        db.collection("users").document(uid).update("fcmToken", token).await()
    }

    override fun logout() {
        auth.signOut()
    }

    private fun DocumentSnapshot.toUserProfile(): UserProfile? {
        if (!exists()) return null
        return UserProfile(
            uid = getString("uid") ?: id,
            email = getString("email") ?: "",
            fullName = getString("fullName") ?: "",
            phone = getString("phone"),
            role = UserRole.fromString(getString("role")),
            doctorId = getString("doctorId"),
            fcmToken = getString("fcmToken")
        )
    }
}