package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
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
            ?: throw IllegalStateException("ابتدا باید با حساب گوگل وارد شوید.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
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
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProfile(
        firstName: String,
        lastName: String,
        nationalId: String,
        phoneNumber: String,
        privacyAccepted: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email
                ?: return Result.failure(IllegalStateException("ایمیل حساب گوگل یافت نشد."))
            val cleanFirst = firstName.trim()
            val cleanLast = lastName.trim()
            val cleanNational = ValidationUtils.cleanNationalId(nationalId)
            val cleanPhone = ValidationUtils.cleanPhone(phoneNumber)

            require(cleanFirst.length in 2..50) { "نام باید بین ۲ تا ۵۰ حرف باشد." }
            require(cleanLast.length in 2..50) { "نام خانوادگی باید بین ۲ تا ۵۰ حرف باشد." }
            require(cleanNational.length == 10 && cleanNational.all { it.isDigit() }) {
                "کد ملی باید دقیقاً ۱۰ رقم باشد."
            }
            require(ValidationUtils.isValidPhone(cleanPhone)) {
                "شماره تلفن وارد شده معتبر نیست."
            }
            require(privacyAccepted) { "پذیرش قوانین ثبت‌نام الزامی است." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "email" to email,
                "firstName" to cleanFirst,
                "lastName" to cleanLast,
                "nationalId" to cleanNational,
                "phoneNumber" to cleanPhone,
                "privacyAccepted" to true,
                "totalMessages" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            db.collection("users").document(userId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logMessage(
        role: String,
        mode: String,
        content: String,
        meta: String? = null,
        incrementUserCounter: Boolean = false
    ): Result<Unit> {
        var docPath = "users/unauthenticated/messages"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim().take(20000)
            if (trimmed.isEmpty()) return Result.success(Unit)

            val msgRef = db.collection("users").document(uid).collection("messages").document()
            docPath = msgRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to role,
                "mode" to mode,
                "content" to trimmed,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val safeMeta = meta?.trim()?.take(500)
            if (!safeMeta.isNullOrEmpty()) {
                payload["meta"] = safeMeta
            }
            msgRef.set(payload).await()

            if (incrementUserCounter) {
                try {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "totalMessages" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (counterErr: CancellationException) {
                    throw counterErr
                } catch (counterErr: Exception) {
                    // Admin may chat without having registered a regular profile doc
                    handleFirestoreError(counterErr, OperationType.UPDATE, "users/$uid")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin-only operations (enforced in firestore.rules) ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun deleteMessage(targetUserId: String, messageId: String): Result<Unit> {
        val path = "users/$targetUserId/messages/$messageId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank() && messageId.isNotBlank())
            db.collection("users").document(targetUserId)
                .collection("messages").document(messageId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfile(targetUserId: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank())
            db.collection("users").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
