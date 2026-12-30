package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MainTab
import com.example.ui.theme.GoonjTheme

@Composable
fun BottomNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onDropVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val glowTransition = rememberInfiniteTransition(label = "mic_fab_glow")
    val glowScale by glowTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Glassmorphic pill dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (c.isDark) 0.dp else 12.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.08f),
                )
                .clip(RoundedCornerShape(24.dp))
                .background(c.navDockBg)
                .border(1.dp, c.borderSubtle, RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            NavTabItem(
                label = stringResource(R.string.nav_map),
                selected = currentTab == MainTab.MAP,
                selectedIcon = Icons.Rounded.Map,
                unselectedIcon = Icons.Outlined.Map,
                testTag = "nav_tab_map",
                onClick = { onSelectTab(MainTab.MAP) },
                modifier = Modifier.weight(1f),
            )
            NavTabItem(
                label = stringResource(R.string.nav_discover),
                selected = currentTab == MainTab.DISCOVER,
                selectedIcon = Icons.Rounded.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                testTag = "nav_tab_discover",
                onClick = { onSelectTab(MainTab.DISCOVER) },
                modifier = Modifier.weight(1f),
            )

            // Center spacer for glowing floating mic FAB
            Spacer(modifier = Modifier.weight(1.1f))

            NavTabItem(
                label = stringResource(R.string.nav_chains),
                selected = currentTab == MainTab.CHAINS,
                selectedIcon = Icons.Rounded.Forum,
                unselectedIcon = Icons.Outlined.Forum,
                testTag = "nav_tab_chains",
                onClick = { onSelectTab(MainTab.CHAINS) },
                modifier = Modifier.weight(1f),
            )
            NavTabItem(
                label = stringResource(R.string.nav_profile),
                selected = currentTab == MainTab.PROFILE,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_tab_profile",
                onClick = { onSelectTab(MainTab.PROFILE) },
                modifier = Modifier.weight(1f),
            )
        }

        // Elevated Center Gradient Microphone FAB ("Drop Voice")
        val dropVoiceCd = stringResource(R.string.nav_drop_voice)
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(66.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .scale(glowScale)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                c.orange.copy(alpha = if (c.isDark) 0.28f else 0.22f),
                                c.teal.copy(alpha = if (c.isDark) 0.28f else 0.22f),
                            )
                        )
                    ),
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = c.orange, spotColor = c.teal)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(c.orange, Color(0xFFF59E0B), c.teal),
                        )
                    )
                    .border(2.dp, c.bg, CircleShape)
                    .semantics { contentDescription = dropVoiceCd }
                    .testTag("drop_voice_fab")
                    .clickable(onClick = onDropVoiceClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = c.onAccent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val tint = if (selected) c.teal else c.textMuted
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 26.dp, color = c.teal),
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) c.textPrimary else c.textMuted,
            maxLines = 1,
        )
    }
}
