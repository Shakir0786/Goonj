package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackState
import com.example.data.PinCategory
import com.example.data.VoicePinUiModel
import com.example.map.GeoUtils
import com.example.ui.theme.GoonjTheme

@Composable
fun PinDetailCard(
    pin: VoicePinUiModel?,
    playbackState: PlaybackState,
    onPlayToggle: (VoicePinUiModel) -> Unit,
    onSeek: (String, Float) -> Unit,
    onWalkHere: (VoicePinUiModel) -> Unit,
    onAddReply: (String) -> Unit,
    onOpenChain: (String) -> Unit,
    onClaimCoupon: (String) -> Unit,
    onUnlockSecretPin: (String, String) -> Boolean,
    onToggleLike: (VoicePinUiModel) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    AnimatedVisibility(
        visible = pin != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier,
    ) {
        if (pin != null) {
            val entity = pin.entity
            val category = entity.category
            val accent = category.themeColor(c)
            val isThisPlaying = playbackState.activeAudioId == entity.id && playbackState.isPlaying
            val progress = if (playbackState.activeAudioId == entity.id) playbackState.progressFraction else 0f
            val elapsed = if (playbackState.activeAudioId == entity.id) playbackState.elapsedSec else 0

            var pinInput by remember(entity.id) { mutableStateOf("") }
            var pinError by remember(entity.id) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .shadow(
                        elevation = if (c.isDark) 20.dp else 14.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = accent.copy(alpha = if (c.isDark) 0.35f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.14f),
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(colors = listOf(c.cardDeepStart, c.cardDeepEnd))
                    )
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(24.dp))
                    .padding(14.dp)
                    .testTag("pin_detail_card"),
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val badgeColor = if (pin.isAccessible) c.emerald else c.orange
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(badgeColor.copy(alpha = 0.15f))
                                .border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (pin.isAccessible) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (pin.isAccessible) {
                                    "Unlocked"
                                } else {
                                    "Locked · ${GeoUtils.formatDistance(pin.distanceMeters)} away"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (category == PinCategory.HIDDEN_OFFER) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = c.gold,
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            Text(
                                text = category.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_pin_card_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = c.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entity.authorHandle,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.teal,
                    )
                    Text(
                        text = "· ${GeoUtils.formatTimeAgo(entity.createdAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = c.textMuted,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = GeoUtils.formatExpiry(entity.expiresAtMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    !pin.isAccessible -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surfaceElevated.copy(alpha = 0.85f))
                                .border(1.dp, c.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            WaveformView(
                                amplitudes = entity.waveformBars,
                                progress = 0f,
                                isLocked = true,
                                height = 34.dp,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(c.lockedPillBg)
                                    .border(1.dp, c.orange.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = c.orange,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Walk closer (${GeoUtils.formatDistance(pin.distanceMeters)} away)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { onWalkHere(pin) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("walk_here_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.teal,
                                contentColor = c.onAccent,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsWalk,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Navigate / Walk Here",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    pin.needsSecretPin -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.cyan.copy(alpha = 0.08f))
                                .border(1.dp, c.cyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = c.cyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.unlock_pin_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.cyan,
                                )
                            }
                            Text(
                                text = entity.transcriptHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = {
                                        if (it.length <= 4 && it.all(Char::isDigit)) {
                                            pinInput = it
                                            pinError = false
                                        }
                                    },
                                    placeholder = { Text("4-digit PIN", color = c.textMuted) },
                                    singleLine = true,
                                    isError = pinError,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = c.cyan,
                                        unfocusedBorderColor = c.borderStrong,
                                        focusedTextColor = c.textPrimary,
                                        unfocusedTextColor = c.textPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("secret_pin_input"),
                                )
                                Button(
                                    onClick = {
                                        val ok = onUnlockSecretPin(entity.id, pinInput)
                                        if (!ok) pinError = true
                                    },
                                    enabled = pinInput.length == 4,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("unlock_pin_submit"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = c.cyan,
                                        contentColor = c.onAccent,
                                    ),
                                ) {
                                    Text("Unlock", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (pinError) {
                                Text(
                                    text = "Incorrect PIN. Try again.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.rose,
                                )
                            }
                        }
                    }

                    else -> {
                        if (entity.transcriptHint.isNotBlank()) {
                            Text(
                                text = entity.transcriptHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surfaceElevated.copy(alpha = 0.9f))
                                .border(1.dp, c.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(c.orange, c.teal)))
                                    .testTag("pin_card_play_button")
                                    .clickable { onPlayToggle(pin) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = c.onAccent,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                WaveformView(
                                    amplitudes = entity.waveformBars,
                                    progress = if (isThisPlaying || progress > 0f) progress else 0.28f,
                                    height = 30.dp,
                                    onSeek = { frac -> onSeek(entity.id, frac) },
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = GeoUtils.formatDuration(elapsed),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.teal,
                                    )
                                    Text(
                                        text = GeoUtils.formatDuration(entity.durationSec),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textMuted,
                                    )
                                }
                            }
                        }

                        if (category == PinCategory.HIDDEN_OFFER && !entity.couponCode.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            CouponScratchCard(
                                code = entity.couponCode,
                                description = entity.couponDescription ?: "Local Offer Unlocked",
                                isClaimed = entity.isCouponClaimed,
                                onClaim = { onClaimCoupon(entity.id) },
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(c.chipNeutralBg)
                                        .clickable { onToggleLike(pin) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("pin_like_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (entity.isLikedByUser) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Like voice note",
                                        tint = if (entity.isLikedByUser) c.rose else c.textSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = entity.likesCount.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textPrimary,
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(c.chipNeutralBg)
                                        .clickable { onOpenChain(entity.id) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("pin_open_chain_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = "View voice chain",
                                        tint = c.teal,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${pin.replies.size} ${if (pin.replies.size == 1) "reply" else "replies"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textPrimary,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(c.orange.copy(alpha = 0.16f))
                                    .border(1.dp, c.orange.copy(alpha = 0.7f), RoundedCornerShape(50))
                                    .testTag("add_reply_button")
                                    .clickable { onAddReply(entity.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.add_reply_cta),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.orange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
