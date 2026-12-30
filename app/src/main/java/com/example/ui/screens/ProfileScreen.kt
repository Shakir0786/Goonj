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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.BadgeItem
import com.example.data.VoicePinUiModel
import com.example.firebase.FirestoreModerationLog
import com.example.map.GeoUtils
import com.example.p2p.DiscoveredPeer
import com.example.p2p.P2pUiState
import com.example.ui.components.LegalLinksCard
import com.example.ui.components.LocalStorageCleanupCard
import com.example.ui.components.P2pSharingCard
import com.example.ui.theme.GoonjTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser

@Composable
fun ProfileScreen(
    userHandle: String,
    neighborhood: String,
    allPins: List<VoicePinUiModel>,
    badges: List<BadgeItem>,
    currentUser: FirebaseUser?,
    moderationLogs: List<FirestoreModerationLog>,
    p2pState: P2pUiState,
    p2pRequiredPermissions: Array<String>,
    lastCleanupDeletedCount: Int,
    themeMode: ThemeMode,
    liveRadarEnabled: Boolean,
    demoWalkEnabled: Boolean,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onStartP2pDiscovery: () -> Unit,
    onStopP2pDiscovery: () -> Unit,
    onConnectP2pPeer: (DiscoveredPeer) -> Unit,
    onCleanupLocalData: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleLiveRadar: (Boolean) -> Unit,
    onToggleDemoWalk: (Boolean) -> Unit,
    onOpenPinOnMap: (String) -> Unit,
    onDeletePin: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_profile_avatar_1798614249296)
    } else null

    val droppedPins = allPins.filter { it.entity.isDroppedByUser }
    val unlockedCount = allPins.count { it.isAccessible }
    val activeChainsCount = allPins.count { it.userParticipated || it.replies.isNotEmpty() }
    val claimedOffers = allPins.filter { it.entity.isCouponClaimed && !it.entity.couponCode.isNullOrBlank() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(top = 94.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Explorer Header Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (c.isDark) 0.dp else 6.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(colors = listOf(c.profileGradStart, c.profileGradEnd)))
                    .border(1.dp, c.teal.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.dp, Brush.linearGradient(listOf(c.teal, c.orange)), CircleShape),
                ) {
                    AsyncImage(
                        model = R.drawable.img_profile_avatar_1798614249296,
                        contentDescription = stringResource(R.string.cd_profile_avatar),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userHandle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Radar Explorer · $neighborhood",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.teal,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.orange.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Radar, null, tint = c.orange, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${badges.count { it.unlocked }} / ${badges.size} Badges Earned",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.orange,
                        )
                    }
                }
            }
        }

        // 4 Stats Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("Dropped", droppedPins.size.toString(), c.orange, Modifier.weight(1f))
                StatTile("Unlocked", unlockedCount.toString(), c.teal, Modifier.weight(1f))
                StatTile("Chains", activeChainsCount.toString(), c.purple, Modifier.weight(1f))
                StatTile("Offers", claimedOffers.size.toString(), c.gold, Modifier.weight(1f))
            }
        }

        // Google Account & Cloud Sync Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surfaceCard)
                    .border(
                        1.dp,
                        if (currentUser != null) c.teal.copy(alpha = 0.45f) else c.orange.copy(alpha = 0.45f),
                        RoundedCornerShape(20.dp),
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentUser?.photoUrl != null) {
                        AsyncImage(
                            model = currentUser.photoUrl,
                            contentDescription = stringResource(R.string.cd_google_avatar),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, c.teal, CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background((if (currentUser != null) c.teal else c.orange).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = if (currentUser != null) c.teal else c.orange,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (currentUser != null) {
                                currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Google User"
                            } else {
                                "Google Cloud Sync"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (currentUser != null) {
                                currentUser.email ?: "Google अकाउंट सत्यापित"
                            } else {
                                "पोस्टिंग व रिप्लाई के लिए साइन इन करें"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (currentUser != null) c.teal else c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (currentUser != null) {
                    Text(
                        text = stringResource(R.string.moderation_storage_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                    OutlinedButton(
                        onClick = onSignOutClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_sign_out_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Logout, null, tint = c.rose, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.auth_sign_out),
                            color = c.rose,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else {
                    Button(
                        onClick = onSignInClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.teal,
                            contentColor = c.onAccent,
                        ),
                    ) {
                        Icon(Icons.Rounded.AccountCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.auth_google_cta),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        // P2P Nearby Sharing Card (Bluetooth / Wi-Fi Direct within 5 km)
        item {
            P2pSharingCard(
                p2pState = p2pState,
                requiredPermissions = p2pRequiredPermissions,
                onStartDiscovery = onStartP2pDiscovery,
                onStopDiscovery = onStopP2pDiscovery,
                onPeerClick = onConnectP2pPeer,
            )
        }

        // On-Device Storage & Automatic Old Data Cleanup Card
        item {
            LocalStorageCleanupCard(
                lastDeletedCount = lastCleanupDeletedCount,
                onCleanupNow = onCleanupLocalData,
            )
        }

        // Appearance Theme Selector Card (System / Dark / Light)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surfaceCard)
                    .border(1.dp, c.borderSubtle, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.theme_section_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == themeMode
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        }
                        val accent = when (mode) {
                            ThemeMode.SYSTEM -> c.cyan
                            ThemeMode.DARK -> c.teal
                            ThemeMode.LIGHT -> c.orange
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accent.copy(alpha = 0.16f) else c.surfaceElevated)
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) accent else c.borderSubtle,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectThemeMode(mode) }
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                                .testTag("theme_mode_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (selected) accent else c.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) accent else c.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Radar Preferences Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surfaceCard)
                    .border(1.dp, c.borderSubtle, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Radar Controls",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Radar Alerts", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        Text("Toast notification when entering 20m of a pin", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                    Switch(
                        checked = liveRadarEnabled,
                        onCheckedChange = onToggleLiveRadar,
                        colors = SwitchDefaults.colors(checkedThumbColor = c.onAccent, checkedTrackColor = c.teal),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Simulate Walk / Demo Mode", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                        Text("Tap anywhere on the radar map to move GPS", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                    Switch(
                        checked = demoWalkEnabled,
                        onCheckedChange = onToggleDemoWalk,
                        colors = SwitchDefaults.colors(checkedThumbColor = c.onAccent, checkedTrackColor = c.orange),
                    )
                }
            }
        }

        // Claimed Offers Vault
        if (claimedOffers.isNotEmpty()) {
            item {
                Text("Claimed Offers Vault", style = MaterialTheme.typography.titleMedium, color = c.gold)
            }
            items(claimedOffers, key = { "offer_${it.entity.id}" }) { offer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.gold.copy(alpha = 0.12f))
                        .border(1.dp, c.gold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .clickable { onOpenPinOnMap(offer.entity.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CardGiftcard, null, tint = c.gold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(offer.entity.title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
                            Text(offer.entity.couponDescription ?: "", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        }
                    }
                    Text(
                        text = offer.entity.couponCode.orEmpty(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.gold,
                    )
                }
            }
        }

        // Badges Section
        item {
            Text("Explorer Badges", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.forEach { badge ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surfaceCard)
                            .border(
                                1.dp,
                                if (badge.unlocked) badge.color.copy(alpha = 0.55f) else c.borderSubtle,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (badge.unlocked) badge.color.copy(alpha = 0.18f)
                                    else c.surfaceElevated
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = if (badge.unlocked) badge.color else c.textMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (badge.unlocked) c.textPrimary else c.textMuted,
                            )
                            Text(badge.subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                        if (badge.unlocked) {
                            Icon(Icons.Rounded.CheckCircle, "Unlocked", tint = badge.color, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // User Dropped Voices
        item {
            Text("Your Dropped Voices", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
        }
        if (droppedPins.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceCard)
                        .border(1.dp, c.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tap the glowing Mic button below to drop your first voice note on the radar!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }
            }
        } else {
            items(droppedPins, key = { "mine_${it.entity.id}" }) { pin ->
                val accent = pin.entity.category.themeColor(c)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surfaceCard)
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable { onOpenPinOnMap(pin.entity.id) }
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pin.entity.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pin.entity.category.shortName} · ${GeoUtils.formatDuration(pin.entity.durationSec)} · ${GeoUtils.formatExpiry(pin.entity.expiresAtMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                        )
                    }
                    IconButton(
                        onClick = { onDeletePin(pin.entity.id) },
                        modifier = Modifier.testTag("delete_pin_${pin.entity.id}"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.cd_delete_pin), tint = c.rose, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // AI Moderation Safety Logs
        if (moderationLogs.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = c.rose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI मॉडरेशन सुरक्षा लॉग (${moderationLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.rose,
                    )
                }
            }
            items(moderationLogs.take(5), key = { "modlog_${it.logId}" }) { log ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.rose.copy(alpha = 0.1f))
                        .border(1.dp, c.rose.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Text(
                        text = "${log.category} · ${log.severity} · ${log.contentType}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.rose,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = log.reasonHi,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textPrimary,
                    )
                }
            }
        }

        // Legal & Privacy Policy / Terms & Conditions Card
        item {
            LegalLinksCard(
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTerms = onOpenTerms,
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    Column(
        modifier = modifier
            .shadow(if (c.isDark) 0.dp else 3.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.04f))
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceCard)
            .border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            maxLines = 1,
        )
    }
}
