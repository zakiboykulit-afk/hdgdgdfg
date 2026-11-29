package com.example.data.cloud

import android.content.Context
import android.os.Build
import com.example.R
import com.example.data.prefs.LauncherSettings
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CloudAccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    fun observeBackups(userId: String): Flow<List<LauncherBackup>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val collectionPath = "users/$userId/backups"
        return db.collection("users").document(userId).collection("backups")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LauncherBackup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                }
                throw error
            }
    }

    suspend fun syncSignedInUserProfile(
        email: String,
        displayName: String?,
        photoUrl: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeEmail = email.trim().take(254)
            require(safeEmail.length >= 3) { "Valid Gmail address is required." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().awaitTask()

            val cleanName = displayName?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val cleanPhoto = photoUrl?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }

            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "email" to safeEmail,
                    "displayName" to cleanName,
                    "photoUrl" to cleanPhoto,
                    "role" to "user",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).awaitTask()
            } else {
                val updatePayload = mapOf(
                    "email" to safeEmail,
                    "displayName" to cleanName,
                    "photoUrl" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveLauncherBackup(settings: LauncherSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/backups/current"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("backups").document("current")
            docPath = docRef.path

            val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
                .ifBlank { "Android Device" }
                .take(80)
            val themeSummary = LauncherCloudCodec.buildThemeSummary(settings).ifBlank { "Default" }
            val animSummary = LauncherCloudCodec.buildAnimationSummary(settings).ifBlank { "Spring" }
            val custJson = LauncherCloudCodec.encodeCustomizationJson(settings.customization)
            val animJson = settings.animationConfig.toJsonString().take(8000).ifBlank { "{}" }

            val existing = docRef.get().awaitTask()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "deviceLabel" to deviceName,
                    "themeSuiteSummary" to themeSummary,
                    "animationPresetSummary" to animSummary,
                    "customizationJson" to custJson,
                    "animationJson" to animJson,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).awaitTask()
            } else {
                val updatePayload = mapOf(
                    "deviceLabel" to deviceName,
                    "themeSuiteSummary" to themeSummary,
                    "animationPresetSummary" to animSummary,
                    "customizationJson" to custJson,
                    "animationJson" to animJson,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
