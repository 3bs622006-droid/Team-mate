package com.example.teammate.ui.auth

import com.example.teammate.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {

    // lazy عشان الـ Preview ميتعطلش
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    val isLoggedIn: Boolean
        get() = auth.currentUser != null

    suspend fun login(email: String, password: String): UserProfile {
        val user = auth.signInWithEmailAndPassword(email, password).await().user
            ?: throw IllegalStateException("Login failed")
        return loadProfile(user.uid, user.email.orEmpty())
    }

    suspend fun register(
        name: String,
        email: String,
        academicId: String,
        password: String
    ): UserProfile {
        val cleanId = academicId.trim()

        val existing = db.collection("users")
            .whereEqualTo("academicId", cleanId)
            .limit(1)
            .get()
            .await()

        if (!existing.isEmpty) {
            throw DuplicateStudentIdException()
        }

        val user = auth.createUserWithEmailAndPassword(email, password).await().user
            ?: throw IllegalStateException("Registration failed")

        val profile = UserProfile(
            id = user.uid,
            name = name,
            academicId = cleanId,
            email = email,
            role = "Member"
        )

        try {
            db.collection("users").document(user.uid).set(
                hashMapOf(
                    "id" to profile.id,
                    "name" to profile.name,
                    "academicId" to profile.academicId,
                    "email" to profile.email,
                    "role" to profile.role
                )
            ).await()
        } catch (e: Exception) {
            // لو الحفظ فشل نمسح الحساب عشان ميبقاش فيه يوزر من غير بيانات
            runCatching { user.delete().await() }
            throw e
        }
        return profile
    }

    suspend fun loadCurrentProfile(): UserProfile? {
        val user = auth.currentUser ?: return null
        return loadProfile(user.uid, user.email.orEmpty())
    }

    fun logout() = auth.signOut()

    private suspend fun loadProfile(uid: String, fallbackEmail: String): UserProfile {
        val doc = db.collection("users").document(uid).get().await()
        return UserProfile(
            id = uid,
            name = doc.getString("name") ?: fallbackEmail.substringBefore("@"),
            academicId = doc.getString("academicId").orEmpty(),
            email = doc.getString("email") ?: fallbackEmail,
            role = doc.getString("role") ?: "Member"
        )
    }
}