package com.example.data.auth

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class UserProfileSyncOutcome {
    CREATED_NEW_USER,
    EXISTING_USER_UPDATED
}

class UserProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user profile listener." }
        val docRef = db.collection("users").document(userId)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path, auth)
                    }
                    throw error
                }
        )
    }

    /**
     * Ensures a Firestore profile exists at /users/{uid}.
     * - New users: creates /users/{uid} with createdAt, lastLoginAt, updatedAt server timestamps.
     * - Existing users: updates displayName, email, optional photoUrl, lastLoginAt, and updatedAt
     *   without overwriting createdAt or creating duplicate accounts.
     */
    suspend fun syncUserProfileOnLogin(user: FirebaseUser): Result<UserProfileSyncOutcome> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user changed; refusing cross-user write." }
            require(uid.isNotBlank() && uid.length <= 128) { "Invalid user UID" }

            val docRef = db.collection("users").document(uid)
            val existingSnapshot = docRef.get().await()

            val sanitizedEmail = sanitizeEmail(user.email, uid)
            val sanitizedName = sanitizeDisplayName(user.displayName, sanitizedEmail)
            val sanitizedPhotoUrl = sanitizePhotoUrl(user.photoUrl?.toString())

            if (!existingSnapshot.exists()) {
                val createPayload = buildCreateUserProfilePayload(
                    uid = uid,
                    displayName = sanitizedName,
                    email = sanitizedEmail,
                    photoUrl = sanitizedPhotoUrl
                )
                docRef.set(createPayload).await()
                Result.success(UserProfileSyncOutcome.CREATED_NEW_USER)
            } else {
                val updatePayload = buildUpdateUserProfilePayload(
                    displayName = sanitizedName,
                    email = sanitizedEmail,
                    photoUrl = sanitizedPhotoUrl
                )
                docRef.update(updatePayload).await()
                Result.success(UserProfileSyncOutcome.EXISTING_USER_UPDATED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath, auth)
            Result.failure(e)
        }
    }

    companion object {
        internal fun sanitizeEmail(rawEmail: String?, uid: String): String {
            val trimmed = rawEmail?.trim().orEmpty()
            return when {
                trimmed.length in 3..254 -> trimmed
                trimmed.length > 254 -> trimmed.take(254)
                else -> "${uid.take(32)}@google.user"
            }
        }

        internal fun sanitizeDisplayName(rawName: String?, fallbackEmail: String): String {
            val trimmed = rawName?.trim().orEmpty()
            return if (trimmed.isNotBlank()) {
                trimmed.take(120)
            } else {
                fallbackEmail.substringBefore('@').ifBlank { "সাদি ব্যবহারকারী" }.take(120)
            }
        }

        internal fun sanitizePhotoUrl(rawUrl: String?): String? {
            val trimmed = rawUrl?.trim().orEmpty()
            return if (trimmed.isNotBlank() && trimmed.length <= 1000) trimmed else null
        }

        internal fun buildCreateUserProfilePayload(
            uid: String,
            displayName: String,
            email: String,
            photoUrl: String?
        ): Map<String, Any> {
            @Suppress("UNCHECKED_CAST")
            return mapOf(
                "uid" to uid,
                "displayName" to displayName,
                "email" to email,
                "photoUrl" to photoUrl,
                "createdAt" to FieldValue.serverTimestamp(),
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }

        internal fun buildUpdateUserProfilePayload(
            displayName: String,
            email: String,
            photoUrl: String?
        ): Map<String, Any> {
            @Suppress("UNCHECKED_CAST")
            return mapOf(
                "displayName" to displayName,
                "email" to email,
                "photoUrl" to photoUrl,
                "lastLoginAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }
    }
}
