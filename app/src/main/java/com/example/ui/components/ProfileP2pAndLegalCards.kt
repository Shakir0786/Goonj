package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.p2p.DiscoveredPeer
import com.example.p2p.P2pTransport
import com.example.p2p.P2pUiState
import com.example.ui.theme.GoonjTheme

@Composable
fun P2pSharingCard(
    p2pState: P2pUiState,
    requiredPermissions: Array<String>,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onPeerClick: (DiscoveredPeer) -> Unit,
) {
    val c = GoonjTheme.colors
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onStartDiscovery()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            .clip(RoundedCornerShape(20.dp))
            .background(c.surfaceCard)
            .border(1.dp, c.cyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.cyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Devices, null, tint = c.cyan, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.p2p_section_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary,
                    )
                    Text(
                        text = "सीधे डिवाइस-टू-डिवाइस ट्रांसफर · कोई क्लाउड सर्वर नहीं",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                }
            }
        }

        // Hardware support pills
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TransportChip(
                icon = Icons.Rounded.Wifi,
                label = if (p2pState.isWifiDirectSupported) "Wi-Fi Direct तैयार" else "Wi-Fi Direct अनुपलब्ध",
                active = p2pState.isWifiDirectSupported,
            )
            TransportChip(
                icon = Icons.Rounded.Bluetooth,
                label = when {
                    !p2pState.isBluetoothSupported -> "Bluetooth अनुपलब्ध"
                    p2pState.isBluetoothEnabled -> "Bluetooth चालू"
                    else -> "Bluetooth बंद"
                },
                active = p2pState.isBluetoothSupported && p2pState.isBluetoothEnabled,
            )
        }

        Text(
            text = p2pState.statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
        )

        if (p2pState.peers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                p2pState.peers.forEach { peer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceElevated)
                            .border(1.dp, c.cyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { onPeerClick(peer) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("p2p_peer_${peer.address}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (peer.transport == P2pTransport.WIFI_DIRECT) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = c.cyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = peer.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (peer.transport == P2pTransport.WIFI_DIRECT) "Wi-Fi Direct" else "Bluetooth",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary,
                                )
                            }
                        }
                        Text(
                            text = if (peer.isConnected) "कनेक्टेड" else "भेजें",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.cyan,
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                if (p2pState.isDiscovering) {
                    onStopDiscovery()
                } else {
                    permLauncher.launch(requiredPermissions)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("p2p_scan_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (p2pState.isDiscovering) c.orange else c.cyan,
                contentColor = c.onAccent,
            ),
        ) {
            if (p2pState.isDiscovering || p2pState.isTransferring) {
                CircularProgressIndicator(
                    color = c.onAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (p2pState.isDiscovering) {
                    stringResource(R.string.p2p_stop_cta)
                } else {
                    stringResource(R.string.p2p_scan_cta)
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("भेजे गए नोट्स: ${p2pState.sentCount}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            Text("प्राप्त नोट्स: ${p2pState.receivedCount}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }
    }
}

@Composable
private fun TransportChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
) {
    val c = GoonjTheme.colors
    val tint = if (active) c.teal else c.textMuted
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
        )
    }
}

@Composable
fun LocalStorageCleanupCard(
    lastDeletedCount: Int,
    onCleanupNow: () -> Unit,
) {
    val c = GoonjTheme.colors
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoDelete, null, tint = c.gold, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ऑन-डिवाइस स्टोरेज और ऑटो-डिलीट",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
            )
        }
        Text(
            text = "कोई सेंट्रलाइज़्ड क्लाउड स्टोरेज नहीं है। लोकेशन का उपयोग सिर्फ 5 km दायरे में खोज के लिए होता है और एक्सपायर या 7 दिन से पुराने नोट्स अपने आप डिलीट होते रहते हैं।",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
        )
        if (lastDeletedCount > 0) {
            Text(
                text = "पिछली सफ़ाई में $lastDeletedCount पुराने आइटम हटाए गए",
                style = MaterialTheme.typography.labelSmall,
                color = c.teal,
            )
        }
        OutlinedButton(
            onClick = onCleanupNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("cleanup_local_data_button"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Rounded.AutoDelete, null, tint = c.gold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.cleanup_now_cta),
                color = c.gold,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
fun LegalLinksCard(
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val c = GoonjTheme.colors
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
            text = stringResource(R.string.legal_section_title),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = c.textPrimary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("profile_privacy_policy_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.PrivacyTip, null, tint = c.teal, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    color = c.teal,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            OutlinedButton(
                onClick = onOpenTerms,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("profile_terms_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Description, null, tint = c.orange, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Terms",
                    color = c.orange,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}
