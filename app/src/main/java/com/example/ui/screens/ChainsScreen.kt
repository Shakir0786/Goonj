package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackState
import com.example.data.PinCategory
import com.example.data.VoicePinUiModel
import com.example.data.VoiceReplyEntity
import com.example.map.GeoUtils
import com.example.ui.components.WaveformView
import com.example.ui.theme.GoonjTheme

@Composable
fun ChainsScreen(
    chains: List<VoicePinUiModel>,
    playbackState: PlaybackState,
    onPlayAudio: (audioId: String, filePath: String?, durationSec: Int, category: PinCategory) -> Unit,
    onSeekAudio: (audioId: String, fraction: Float) -> Unit,
    onAddReply: (String) -> Unit,
    onWalkToPin: (VoicePinUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(top = 92.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Forum, null, tint = c.orange, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VOICE CHAINS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.orange,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Local Audio Threads",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                )
                Text(
                    text = "Listen to back-to-back voice notes left at each spot and add your echo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
            }
        }

        items(chains, key = { it.entity.id }) { chain ->
            VoiceChainThreadCard(
                chain = chain,
                playbackState = playbackState,
                onPlayAudio = onPlayAudio,
                onSeekAudio = onSeekAudio,
                onAddReply = { onAddReply(chain.entity.id) },
                onWalkToPin = { onWalkToPin(chain) },
            )
        }
    }
}

@Composable
private fun VoiceChainThreadCard(
    chain: VoicePinUiModel,
    playbackState: PlaybackState,
    onPlayAudio: (audioId: String, filePath: String?, durationSec: Int, category: PinCategory) -> Unit,
    onSeekAudio: (audioId: String, fraction: Float) -> Unit,
    onAddReply: () -> Unit,
    onWalkToPin: () -> Unit,
) {
    val c = GoonjTheme.colors
    val entity = chain.entity
    val category = entity.category
    val accent = category.themeColor(c)
    val isMainPlaying = playbackState.activeAudioId == entity.id && playbackState.isPlaying
    val mainProgress = if (playbackState.activeAudioId == entity.id) playbackState.progressFraction else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(22.dp))
            .background(c.surfaceCard)
            .border(1.dp, accent.copy(alpha = if (c.isDark) 0.3f else 0.36f), RoundedCornerShape(22.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${entity.authorHandle} · ${GeoUtils.formatDistance(chain.distanceMeters)} · ${chain.replies.size} ${if (chain.replies.size == 1) "reply" else "replies"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                )
            }

            if (chain.userParticipated) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.teal.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "Joined",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.teal,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!chain.isAccessible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceElevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Walk within 20m to unlock thread",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.teal)
                        .clickable(onClick = onWalkToPin)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DirectionsWalk, null, tint = c.onAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Walk",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.onAccent,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceElevated)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(c.orange, c.teal)))
                        .clickable {
                            onPlayAudio(entity.id, entity.audioFilePath, entity.durationSec, category)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isMainPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play voice note",
                        tint = c.onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    WaveformView(
                        amplitudes = entity.waveformBars,
                        progress = if (isMainPlaying || mainProgress > 0f) mainProgress else 0.22f,
                        height = 24.dp,
                        onSeek = { onSeekAudio(entity.id, it) },
                    )
                    Text(
                        text = entity.transcriptHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (chain.replies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    chain.replies.forEach { reply ->
                        ReplyThreadItem(
                            reply = reply,
                            category = category,
                            playbackState = playbackState,
                            onPlay = {
                                onPlayAudio(reply.id, reply.audioFilePath, reply.durationSec, category)
                            },
                            onSeek = { onSeekAudio(reply.id, it) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.orange.copy(alpha = 0.14f))
                    .border(1.dp, c.orange.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddReply)
                    .padding(vertical = 10.dp)
                    .testTag("chain_reply_button_${entity.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Add, null, tint = c.orange, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add 15s Voice Reply",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.orange,
                )
            }
        }
    }
}

@Composable
private fun ReplyThreadItem(
    reply: VoiceReplyEntity,
    category: PinCategory,
    playbackState: PlaybackState,
    onPlay: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    val c = GoonjTheme.colors
    val accent = category.themeColor(c)
    val isPlaying = playbackState.activeAudioId == reply.id && playbackState.isPlaying
    val progress = if (playbackState.activeAudioId == reply.id) playbackState.progressFraction else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.replyBg)
            .border(1.dp, c.borderSubtle, RoundedCornerShape(14.dp))
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent.copy(alpha = 0.8f)),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(c.teal.copy(alpha = 0.16f))
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play reply",
                tint = c.teal,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = reply.authorHandle,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.teal,
                )
                Text(
                    text = "${GeoUtils.formatDuration(reply.durationSec)} · ${GeoUtils.formatTimeAgo(reply.createdAtMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                )
            }
            WaveformView(
                amplitudes = reply.waveformBars,
                progress = if (isPlaying || progress > 0f) progress else 0.3f,
                height = 18.dp,
                startColor = c.teal,
                endColor = c.orange,
                onSeek = onSeek,
            )
            Text(
                text = reply.noteSummary,
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
