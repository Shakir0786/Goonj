package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.PlaybackState
import com.example.data.DiscoverFilter
import com.example.data.PinCategory
import com.example.data.VoicePinUiModel
import com.example.map.GeoUtils
import com.example.ui.theme.GoonjTheme

@Composable
fun DiscoverScreen(
    pins: List<VoicePinUiModel>,
    activeFilter: DiscoverFilter,
    searchQuery: String,
    neighborhood: String,
    playbackState: PlaybackState,
    onSelectFilter: (DiscoverFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayToggle: (VoicePinUiModel) -> Unit,
    onViewOnMap: (String) -> Unit,
    onWalkHere: (VoicePinUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_goonj_banner_1798614248390)
    } else null

    val unlockedCount = pins.count { it.isAccessible }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(top = 92.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .shadow(if (c.isDark) 0.dp else 8.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, c.teal.copy(alpha = 0.3f), RoundedCornerShape(22.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_goonj_banner_1798614248390,
                    contentDescription = stringResource(R.string.cd_discover_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(c.bannerScrimStart, c.bannerScrimMid, Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "NEARBY ECHOES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF2DD4BF),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Discover $neighborhood",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.discoverBannerScrimText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${pins.size} voices sorted by distance · $unlockedCount unlocked",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search stories, alerts, or @handles...", color = c.textMuted) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, null, tint = c.textSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Clear, stringResource(R.string.cd_clear_search), tint = c.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.teal,
                    unfocusedBorderColor = c.borderSubtle,
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surfaceElevated,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiscoverFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) c.teal else c.surfaceElevated)
                            .border(
                                1.dp,
                                if (selected) c.teal else c.borderSubtle,
                                RoundedCornerShape(50),
                            )
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("discover_filter_${filter.name.lowercase()}"),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) c.onAccent else c.textSecondary,
                        )
                    }
                }
            }
        }

        if (pins.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No nearby echoes match this filter yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.textSecondary,
                    )
                }
            }
        } else {
            items(pins, key = { it.entity.id }) { pin ->
                DiscoverPinCard(
                    pin = pin,
                    playbackState = playbackState,
                    onPlayToggle = { onPlayToggle(pin) },
                    onViewOnMap = { onViewOnMap(pin.entity.id) },
                    onWalkHere = { onWalkHere(pin) },
                )
            }
        }
    }
}

@Composable
private fun DiscoverPinCard(
    pin: VoicePinUiModel,
    playbackState: PlaybackState,
    onPlayToggle: () -> Unit,
    onViewOnMap: () -> Unit,
    onWalkHere: () -> Unit,
) {
    val c = GoonjTheme.colors
    val entity = pin.entity
    val category = entity.category
    val accent = category.themeColor(c)
    val isPlaying = playbackState.activeAudioId == entity.id && playbackState.isPlaying

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.surfaceCard)
            .border(1.dp, accent.copy(alpha = if (c.isDark) 0.28f else 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onViewOnMap)
            .padding(14.dp)
            .testTag("discover_card_${entity.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (category == PinCategory.HIDDEN_OFFER) {
                        Icon(Icons.Rounded.CardGiftcard, null, tint = c.gold, modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = category.shortName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }

                Text(
                    text = "${GeoUtils.formatDistance(pin.distanceMeters)} · ${GeoUtils.formatExpiry(entity.expiresAtMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (pin.isAccessible) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (pin.isAccessible) c.emerald else c.orange,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (pin.isAccessible) "Unlocked" else "Locked",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (pin.isAccessible) c.emerald else c.orange,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (pin.isAccessible && !pin.needsSecretPin) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(accent, c.teal)))
                        .clickable(onClick = onPlayToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = c.onAccent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.surfaceElevated)
                        .border(1.dp, c.borderStrong, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = c.textMuted, modifier = Modifier.size(20.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entity.transcriptHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = entity.authorHandle,
                    style = MaterialTheme.typography.labelMedium,
                    color = c.teal,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Forum, null, tint = c.textMuted, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${pin.replies.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                }
            }

            if (!pin.isAccessible) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.teal.copy(alpha = 0.14f))
                        .border(1.dp, c.teal.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .clickable(onClick = onWalkHere)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DirectionsWalk, null, tint = c.teal, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.walk_here_cta),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.teal,
                    )
                }
            } else {
                Text(
                    text = "Open on Radar →",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
            }
        }
    }
}
