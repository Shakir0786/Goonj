package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GoonjTheme

@Composable
fun TopRadarBar(
    neighborhood: String,
    liveRadarEnabled: Boolean,
    demoWalkEnabled: Boolean,
    unreadCount: Int,
    onToggleLiveRadar: (Boolean) -> Unit,
    onToggleDemoWalk: (Boolean) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val pulseTransition = rememberInfiniteTransition(label = "top_radar_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_ring",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(c.topScrimStart, c.topScrimMid, Color.Transparent),
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left Brand + Neighborhood Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(36.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    if (liveRadarEnabled) {
                        drawCircle(
                            color = c.teal.copy(alpha = (1f - pulseProgress) * 0.55f),
                            radius = (size.minDimension / 2f) * (0.45f + pulseProgress * 0.55f),
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c.teal.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = size.minDimension / 2f,
                        ),
                        radius = size.minDimension / 2f,
                        center = center,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(27.dp)
                        .clip(CircleShape)
                        .background(c.surfaceGlass)
                        .border(1.dp, c.teal.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = c.teal,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(5.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 17.sp,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = c.textPrimary,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.teal.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = c.teal,
                        modifier = Modifier.size(9.dp),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = neighborhood,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = c.teal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Right Controls: Live Radar, Demo Walk, Theme Toggle, Notification Bell
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Live Radar Toggle Pill
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("live_radar_toggle")
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (liveRadarEnabled) c.teal.copy(alpha = if (c.isDark) 0.18f else 0.14f) else c.surfaceGlass
                    )
                    .border(
                        width = 1.dp,
                        color = if (liveRadarEnabled) c.teal.copy(alpha = 0.7f) else c.borderSubtle,
                        shape = RoundedCornerShape(50),
                    )
                    .clickable { onToggleLiveRadar(!liveRadarEnabled) }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (liveRadarEnabled) c.teal else c.textSecondary),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.live_radar_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (liveRadarEnabled) c.teal else c.textSecondary,
                    )
                }
            }

            // Demo Walk Mode Toggle Pill
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("demo_walk_toggle")
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (demoWalkEnabled) c.orange.copy(alpha = if (c.isDark) 0.22f else 0.14f) else c.surfaceGlass
                    )
                    .border(
                        width = 1.dp,
                        color = if (demoWalkEnabled) c.orange.copy(alpha = 0.85f) else c.borderSubtle,
                        shape = RoundedCornerShape(50),
                    )
                    .clickable { onToggleDemoWalk(!demoWalkEnabled) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = if (demoWalkEnabled) c.orange else c.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = stringResource(R.string.demo_walk_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (demoWalkEnabled) c.orange else c.textSecondary,
                    )
                }
            }

            // Quick Light/Dark Theme Switch Button
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_quick_toggle_button"),
            ) {
                Icon(
                    imageVector = if (c.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = if (c.isDark) c.gold else c.tealDim,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Notification Bell
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("notifications_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = c.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(c.orange)
                                .border(1.5.dp, c.bg, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
