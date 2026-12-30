package com.example.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.VoicePinEntity
import com.example.data.VoiceReplyEntity
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val displayName: String = "",
    val userHandle: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val droppedCount: Int = 0,
    val blockedCount: Int = 0,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreModerationLog(
    val logId: String = "",
    val userId: String = "",
    val contentType: String = "VOICE_PIN",
    val category: String = "PROFANITY",
    val severity: String = "HIGH",
    val reasonHi: String = "",
    val flaggedExcerpt: String? = null,
    val localAudioDeleted: Boolean = true,
    @ServerTimestamp val createdAt: Date? = null,
)

/**
 * Cloud Firestore helper for Goonj user profiles & AI moderation safety logs only.
 * Per app privacy design, centralized Cloud Storage is NOT used:
 * all recorded voice notes (.m4a) stay stored strictly on-device and transfer directly
 * peer-to-peer over Bluetooth / Wi-Fi Direct within a 5 km radius.
 */
class GoonjFirestoreRepository(context: Context) {

    private val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId)
    }

    private fun userDocRef(uid: String) = firestore.collection("users").document(uid)
    private fun pinsCol(uid: String) = userDocRef(uid).collection("voice_pins")
    private fun repliesCol(uid: String) = userDocRef(uid).collection("voice_replies")
    private fun modLogsCol(uid: String) = userDocRef(uid).collection("moderation_logs")

    fun observeUserPins(uid: String): Flow<List<VoicePinEntity>> =
        pinsCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val pinId = (data["pinId"] as? String) ?: doc.id
                    val lat = (data["latitude"] as? Number)?.toDouble() ?: return@mapNotNull null
                    val lng = (data["longitude"] as? Number)?.toDouble() ?: return@mapNotNull null
                    val createdDate = doc.getTimestamp(
                        "createdAt",
                        com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()
                    val createdMs = createdDate?.time ?: System.currentTimeMillis()
                    VoicePinEntity(
                        id = pinId,
                        title = (data["title"] as? String).orEmpty().ifBlank { "Goonj Voice Note" },
                        transcriptHint = (data["transcriptHint"] as? String).orEmpty(),
                        authorHandle = (data["authorHandle"] as? String).orEmpty().ifBlank { "@explorer" },
                        categoryName = (data["categoryName"] as? String).orEmpty().ifBlank { "STORY" },
                        latitude = lat,
                        longitude = lng,
                        createdAtMs = createdMs,
                        expiresAtMs = (data["expiresAtMs"] as? Number)?.toLong(),
                        durationSec = (data["durationSec"] as? Number)?.toInt() ?: 1,
                        audioFilePath = data["localAudioPath"] as? String,
                        waveformCsv = (data["waveformCsv"] as? String).orEmpty(),
                        couponCode = data["couponCode"] as? String,
                        couponDescription = data["couponDescription"] as? String,
                        isCouponClaimed = data["couponClaimed"] as? Boolean ?: false,
                        lockPinCode = null,
                        isPinUnlocked = true,
                        isUnlockedByProximity = true,
                        isSeeded = false,
                        isDroppedByUser = true,
                        isTrending = false,
                        likesCount = (data["likesCount"] as? Number)?.toInt() ?: 0,
                        isLikedByUser = true,
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                if (error.cause is CancellationException) throw error.cause as CancellationException
                handleFirestoreError(error, OperationType.LIST, "users/$uid/voice_pins")
            }

    fun observeModerationLogs(uid: String): Flow<List<FirestoreModerationLog>> =
        modLogsCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val createdDate = doc.getTimestamp(
                        "createdAt",
                        com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()
                    FirestoreModerationLog(
                        logId = (data["logId"] as? String) ?: doc.id,
                        userId = (data["userId"] as? String) ?: uid,
                        contentType = (data["contentType"] as? String) ?: "VOICE_PIN",
                        category = (data["category"] as? String) ?: "PROFANITY",
                        severity = (data["severity"] as? String) ?: "HIGH",
                        reasonHi = (data["reasonHi"] as? String).orEmpty(),
                        flaggedExcerpt = data["flaggedExcerpt"] as? String,
                        localAudioDeleted = data["localAudioDeleted"] as? Boolean ?: true,
                        createdAt = createdDate,
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                if (error.cause is CancellationException) throw error.cause as CancellationException
                handleFirestoreError(error, OperationType.LIST, "users/$uid/moderation_logs")
            }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        userHandle: String,
    ): Result<Unit> = runCatching {
        val docRef = userDocRef(user.uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val payload = hashMapOf<String, Any?>(
                "userId" to user.uid,
                "displayName" to (user.displayName?.take(80).takeUnless { it.isNullOrBlank() } ?: userHandle),
                "userHandle" to userHandle.take(40),
                "email" to user.email?.take(160),
                "photoUrl" to user.photoUrl?.toString()?.take(500),
                "droppedCount" to 0L,
                "blockedCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
        } else {
            val update = hashMapOf<String, Any?>(
                "displayName" to (user.displayName?.take(80).takeUnless { it.isNullOrBlank() } ?: userHandle),
                "userHandle" to userHandle.take(40),
                "photoUrl" to user.photoUrl?.toString()?.take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.update(update).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
    }

    suspend fun saveVoicePin(
        uid: String,
        pin: VoicePinEntity,
        moderationReason: String?,
    ): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any?>(
            "pinId" to pin.id,
            "userId" to uid,
            "title" to pin.title.take(80),
            "transcriptHint" to pin.transcriptHint.take(300),
            "authorHandle" to pin.authorHandle.take(40),
            "categoryName" to pin.categoryName,
            "latitude" to pin.latitude,
            "longitude" to pin.longitude,
            "durationSec" to pin.durationSec.coerceIn(1, 60).toLong(),
            "waveformCsv" to pin.waveformCsv.take(1000),
            "couponCode" to pin.couponCode?.take(32),
            "couponDescription" to pin.couponDescription?.take(120),
            "couponClaimed" to pin.isCouponClaimed,
            "likesCount" to pin.likesCount.coerceAtLeast(0).toLong(),
            "moderationStatus" to "APPROVED",
            "moderationReason" to moderationReason?.take(240),
            "localAudioPath" to pin.audioFilePath?.take(500),
            "expiresAtMs" to pin.expiresAtMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        pinsCol(uid).document(pin.id).set(payload).await()
        userDocRef(uid).update(
            mapOf(
                "droppedCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/voice_pins/${pin.id}")
    }

    suspend fun updatePinLikeAndCoupon(
        uid: String,
        pinId: String,
        likesCount: Int? = null,
        couponClaimed: Boolean? = null,
    ): Result<Unit> = runCatching {
        val updates = hashMapOf<String, Any?>(
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (likesCount != null) updates["likesCount"] = likesCount.coerceAtLeast(0).toLong()
        if (couponClaimed != null) updates["couponClaimed"] = couponClaimed
        pinsCol(uid).document(pinId).update(updates.filterValues { it != null }).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/voice_pins/$pinId")
    }

    suspend fun deleteVoicePin(uid: String, pinId: String): Result<Unit> = runCatching {
        pinsCol(uid).document(pinId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/voice_pins/$pinId")
    }

    suspend fun saveVoiceReply(
        uid: String,
        reply: VoiceReplyEntity,
    ): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any?>(
            "replyId" to reply.id,
            "pinId" to reply.pinId,
            "userId" to uid,
            "authorHandle" to reply.authorHandle.take(40),
            "noteSummary" to reply.noteSummary.take(200),
            "durationSec" to reply.durationSec.coerceIn(1, 30).toLong(),
            "waveformCsv" to reply.waveformCsv.take(1000),
            "moderationStatus" to "APPROVED",
            "localAudioPath" to reply.audioFilePath?.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        repliesCol(uid).document(reply.id).set(payload).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/voice_replies/${reply.id}")
    }

    suspend fun logBlockedModeration(
        uid: String,
        logId: String,
        contentType: String,
        verdict: ModerationVerdict,
        localAudioDeleted: Boolean,
    ): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any?>(
            "logId" to logId,
            "userId" to uid,
            "contentType" to contentType,
            "category" to verdict.category.take(64),
            "severity" to verdict.severity,
            "reasonHi" to verdict.reasonHi.take(300).ifBlank { "अभद्र भाषा पाई गई।" },
            "flaggedExcerpt" to verdict.flaggedExcerpt.take(200),
            "localAudioDeleted" to localAudioDeleted,
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        modLogsCol(uid).document(logId).set(payload).await()
        userDocRef(uid).update(
            mapOf(
                "blockedCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/moderation_logs/$logId")
    }
}
