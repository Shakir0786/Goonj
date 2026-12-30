package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GoonjDao {
    @Query("SELECT * FROM voice_pins ORDER BY createdAtMs DESC")
    fun observeAllPins(): Flow<List<VoicePinEntity>>

    @Query("SELECT * FROM voice_pins")
    suspend fun getAllPinsOnce(): List<VoicePinEntity>

    @Query("SELECT * FROM voice_pins WHERE id = :id")
    suspend fun getPinById(id: String): VoicePinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPin(pin: VoicePinEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPins(pins: List<VoicePinEntity>)

    @Query("UPDATE voice_pins SET isUnlockedByProximity = 1 WHERE id = :id")
    suspend fun markPinProximityUnlocked(id: String)

    @Query("UPDATE voice_pins SET isPinUnlocked = 1 WHERE id = :id")
    suspend fun markSecretPinUnlocked(id: String)

    @Query("UPDATE voice_pins SET isCouponClaimed = 1 WHERE id = :id")
    suspend fun markCouponClaimed(id: String)

    @Query("UPDATE voice_pins SET isLikedByUser = :liked, likesCount = :count WHERE id = :id")
    suspend fun updateLike(id: String, liked: Boolean, count: Int)

    @Query("DELETE FROM voice_pins WHERE id = :id")
    suspend fun deletePinById(id: String)

    @Query("DELETE FROM voice_replies WHERE pinId = :pinId")
    suspend fun deleteRepliesForPin(pinId: String)

    @Query("SELECT * FROM voice_replies ORDER BY createdAtMs ASC")
    fun observeAllReplies(): Flow<List<VoiceReplyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReply(reply: VoiceReplyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplies(replies: List<VoiceReplyEntity>)

    @Query("SELECT * FROM notifications ORDER BY timestampMs DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("SELECT * FROM voice_pins WHERE expiresAtMs IS NOT NULL AND expiresAtMs <= :nowMs")
    suspend fun getExpiredPins(nowMs: Long): List<VoicePinEntity>

    @Query("SELECT * FROM voice_pins WHERE isSeeded = 0 AND createdAtMs <= :cutoffMs")
    suspend fun getPinsOlderThan(cutoffMs: Long): List<VoicePinEntity>

    @Query("SELECT * FROM voice_replies WHERE isDroppedByUser = 1 AND createdAtMs <= :cutoffMs")
    suspend fun getRepliesOlderThan(cutoffMs: Long): List<VoiceReplyEntity>

    @Query("DELETE FROM voice_replies WHERE id = :id")
    suspend fun deleteReplyById(id: String)

    @Query("DELETE FROM notifications WHERE timestampMs <= :cutoffMs")
    suspend fun deleteNotificationsOlderThan(cutoffMs: Long): Int
}
