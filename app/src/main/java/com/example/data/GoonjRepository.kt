package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.map.GeoPoint
import com.example.map.GeoUtils
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

class GoonjRepository(
    context: Context,
    private val dao: GoonjDao,
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("goonj_prefs", Context.MODE_PRIVATE)

    val pins: Flow<List<VoicePinEntity>> = dao.observeAllPins()
    val replies: Flow<List<VoiceReplyEntity>> = dao.observeAllReplies()
    val notifications: Flow<List<NotificationEntity>> = dao.observeNotifications()

    suspend fun ensureSeeded(anchor: GeoPoint) {
        val alreadySeeded = prefs.getBoolean(KEY_SEEDED, false)
        val existing = dao.getAllPinsOnce()
        if (!alreadySeeded || existing.isEmpty()) {
            dao.insertPins(SeedData.buildSeedPins(anchor))
            dao.insertReplies(SeedData.buildSeedReplies())
            SeedData.buildSeedNotifications().forEach { dao.insertNotification(it) }
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        }
    }

    suspend fun reAnchorSeedPinsIfUntouched(anchor: GeoPoint) {
        val alreadyMoved = prefs.getBoolean(KEY_USER_MOVED_ANCHOR, false)
        if (alreadyMoved) return
        val existing = dao.getAllPinsOnce()
        if (existing.isNotEmpty() && existing.all { it.isSeeded }) {
            dao.insertPins(SeedData.buildSeedPins(anchor))
            prefs.edit().putBoolean(KEY_USER_MOVED_ANCHOR, true).apply()
        }
    }

    suspend fun insertPin(pin: VoicePinEntity) = dao.insertPin(pin)
    suspend fun insertReply(reply: VoiceReplyEntity) = dao.insertReply(reply)
    suspend fun markPinProximityUnlocked(id: String) = dao.markPinProximityUnlocked(id)
    suspend fun markSecretPinUnlocked(id: String) = dao.markSecretPinUnlocked(id)
    suspend fun markCouponClaimed(id: String) = dao.markCouponClaimed(id)
    suspend fun updateLike(id: String, liked: Boolean, count: Int) = dao.updateLike(id, liked, count)
    suspend fun deletePin(id: String) {
        dao.deleteRepliesForPin(id)
        dao.deletePinById(id)
    }

    suspend fun insertNotification(notification: NotificationEntity) =
        dao.insertNotification(notification)

    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()

    fun isLiveRadarEnabled(): Boolean = prefs.getBoolean(KEY_LIVE_RADAR, true)
    fun setLiveRadarEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIVE_RADAR, enabled).apply()
    }

    fun isDemoWalkEnabled(): Boolean = prefs.getBoolean(KEY_DEMO_WALK, false)
    fun setDemoWalkEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_WALK, enabled).apply()
    }

    fun getThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.DARK
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getUserHandle(): String = prefs.getString(KEY_USER_HANDLE, "@meera.sonar") ?: "@meera.sonar"
    fun setUserHandle(handle: String) {
        val clean = if (handle.startsWith("@")) handle.trim() else "@${handle.trim()}"
        prefs.edit().putString(KEY_USER_HANDLE, clean).apply()
    }

    fun getLastCleanupMs(): Long = prefs.getLong(KEY_LAST_CLEANUP_MS, 0L)
    fun getLastCleanupDeletedCount(): Int = prefs.getInt(KEY_LAST_CLEANUP_COUNT, 0)

    /**
     * Automatically deletes expired voice pins, old replies, old notifications,
     * and their corresponding local .m4a audio files from device storage.
     */
    suspend fun cleanupExpiredLocalData(
        nowMs: Long = System.currentTimeMillis(),
        retentionMs: Long = GeoUtils.LOCAL_RETENTION_MS,
    ): Int {
        val cutoffMs = nowMs - retentionMs
        val expiredPins = dao.getExpiredPins(nowMs)
        val stalePins = dao.getPinsOlderThan(cutoffMs)
        val pinsToDelete = (expiredPins + stalePins).distinctBy { it.id }

        var deletedCount = 0
        for (pin in pinsToDelete) {
            deleteLocalAudioFile(pin.audioFilePath)
            dao.deleteRepliesForPin(pin.id)
            dao.deletePinById(pin.id)
            deletedCount++
        }

        val staleReplies = dao.getRepliesOlderThan(cutoffMs)
        for (reply in staleReplies) {
            deleteLocalAudioFile(reply.audioFilePath)
            dao.deleteReplyById(reply.id)
            deletedCount++
        }

        val deletedNotifs = dao.deleteNotificationsOlderThan(cutoffMs)
        deletedCount += deletedNotifs

        prefs.edit()
            .putLong(KEY_LAST_CLEANUP_MS, nowMs)
            .putInt(KEY_LAST_CLEANUP_COUNT, deletedCount)
            .apply()
        return deletedCount
    }

    private fun deleteLocalAudioFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = java.io.File(path)
            if (file.exists()) file.delete()
        }
    }

    companion object {
        private const val KEY_SEEDED = "seeded_v1"
        private const val KEY_USER_MOVED_ANCHOR = "user_moved_anchor"
        private const val KEY_LIVE_RADAR = "live_radar_enabled"
        private const val KEY_DEMO_WALK = "demo_walk_enabled"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_USER_HANDLE = "user_handle"
        private const val KEY_LAST_CLEANUP_MS = "last_cleanup_ms"
        private const val KEY_LAST_CLEANUP_COUNT = "last_cleanup_count"
    }
}
