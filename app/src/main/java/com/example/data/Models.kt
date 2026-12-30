package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ui.theme.GoonjCyan
import com.example.ui.theme.GoonjGold
import com.example.ui.theme.GoonjOrange
import com.example.ui.theme.GoonjPurple
import com.example.ui.theme.GoonjTeal

enum class PinCategory(
    val displayName: String,
    val shortName: String,
    val color: Color,
    val baseFreqHz: Double,
    val chordRatios: List<Double>,
) {
    STORY(
        displayName = "Voice Story",
        shortName = "Story",
        color = GoonjOrange,
        baseFreqHz = 261.63, // C4
        chordRatios = listOf(1.0, 1.25, 1.5, 1.875),
    ),
    LOCAL_ALERT(
        displayName = "Local Alert",
        shortName = "Alert",
        color = GoonjTeal,
        baseFreqHz = 329.63, // E4
        chordRatios = listOf(1.0, 1.2, 1.5, 2.0),
    ),
    HIDDEN_OFFER(
        displayName = "Hidden Offer",
        shortName = "Offer",
        color = GoonjGold,
        baseFreqHz = 392.00, // G4
        chordRatios = listOf(1.0, 1.25, 1.5, 2.0),
    ),
    MUSIC(
        displayName = "Street Music",
        shortName = "Music",
        color = GoonjPurple,
        baseFreqHz = 220.00, // A3
        chordRatios = listOf(1.0, 1.2, 1.5, 1.8, 2.0),
    ),
    SECRET(
        displayName = "Secret Note",
        shortName = "Secret",
        color = GoonjCyan,
        baseFreqHz = 293.66, // D4
        chordRatios = listOf(1.0, 1.189, 1.498, 1.782),
    );

    fun themeColor(colors: com.example.ui.theme.GoonjColors): Color = when (this) {
        STORY -> colors.orange
        LOCAL_ALERT -> colors.teal
        HIDDEN_OFFER -> colors.gold
        MUSIC -> colors.purple
        SECRET -> colors.cyan
    }

    companion object {
        fun fromName(name: String): PinCategory =
            entries.firstOrNull { it.name == name } ?: STORY
    }
}

enum class ExpiryOption(val label: String, val durationMs: Long?) {
    HOURS_24("24 Hours", 24L * 60L * 60L * 1000L),
    DAYS_7("7 Days", 7L * 24L * 60L * 60L * 1000L),
    PERMANENT("Time-Capsule", null),
}

enum class MainTab {
    MAP,
    DISCOVER,
    CHAINS,
    PROFILE,
}

enum class DiscoverFilter(val label: String) {
    ALL("All"),
    TRENDING("Trending"),
    LOCAL_ALERTS("Local Alerts"),
    HIDDEN_OFFERS("Hidden Offers"),
    MUSIC("Music"),
    STORIES("Stories"),
}

@Entity(tableName = "voice_pins")
data class VoicePinEntity(
    @PrimaryKey val id: String,
    val title: String,
    val transcriptHint: String,
    val authorHandle: String,
    val categoryName: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long,
    val expiresAtMs: Long?,
    val durationSec: Int,
    val audioFilePath: String?,
    val waveformCsv: String,
    val couponCode: String?,
    val couponDescription: String?,
    val isCouponClaimed: Boolean,
    val lockPinCode: String?,
    val isPinUnlocked: Boolean,
    val isUnlockedByProximity: Boolean,
    val isSeeded: Boolean,
    val isDroppedByUser: Boolean,
    val isTrending: Boolean,
    val likesCount: Int,
    val isLikedByUser: Boolean,
) {
    val category: PinCategory get() = PinCategory.fromName(categoryName)
    val waveformBars: List<Float>
        get() = waveformCsv.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty { defaultWaveform() }

    companion object {
        fun defaultWaveform(): List<Float> = listOf(
            0.25f, 0.5f, 0.8f, 0.45f, 0.9f, 0.65f, 0.35f, 0.72f,
            0.88f, 0.55f, 0.3f, 0.78f, 0.6f, 0.95f, 0.42f, 0.68f,
            0.5f, 0.82f, 0.38f, 0.62f, 0.75f, 0.4f, 0.55f, 0.32f,
        )
    }
}

@Entity(tableName = "voice_replies")
data class VoiceReplyEntity(
    @PrimaryKey val id: String,
    val pinId: String,
    val authorHandle: String,
    val noteSummary: String,
    val createdAtMs: Long,
    val durationSec: Int,
    val audioFilePath: String?,
    val waveformCsv: String,
    val isDroppedByUser: Boolean,
) {
    val waveformBars: List<Float>
        get() = waveformCsv.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty { VoicePinEntity.defaultWaveform() }
}

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val pinId: String?,
    val title: String,
    val message: String,
    val timestampMs: Long,
    val isRead: Boolean,
)

data class VoicePinUiModel(
    val entity: VoicePinEntity,
    val distanceMeters: Double,
    val replies: List<VoiceReplyEntity>,
) {
    val isWithinUnlockRadius: Boolean get() = distanceMeters <= UNLOCK_RADIUS_METERS
    val isAccessible: Boolean
        get() = isWithinUnlockRadius || entity.isDroppedByUser || entity.isUnlockedByProximity
    val needsSecretPin: Boolean
        get() = !entity.lockPinCode.isNullOrBlank() && !entity.isPinUnlocked && !entity.isDroppedByUser
    val userParticipated: Boolean
        get() = entity.isDroppedByUser || replies.any { it.isDroppedByUser }

    companion object {
        const val UNLOCK_RADIUS_METERS = 20.0
    }
}

data class BadgeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val color: Color,
)

data class UnlockToastState(
    val pinId: String,
    val title: String,
    val distanceMeters: Int,
    val category: PinCategory,
)
