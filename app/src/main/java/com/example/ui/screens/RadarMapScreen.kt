package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackState
import com.example.data.PinCategory
import com.example.data.VoicePinUiModel
import com.example.map.GeoPoint
import com.example.map.GeoUtils
import com.example.map.OsmdroidMapActivity
import com.example.map.TileCacheManager
import com.example.ui.components.PinDetailCard
import com.example.ui.theme.GoonjTheme
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun RadarMapScreen(
    pins: List<VoicePinUiModel>,
    selectedPin: VoicePinUiModel?,
    userLocation: GeoPoint,
    liveRadarEnabled: Boolean,
    demoWalkEnabled: Boolean,
    playbackState: PlaybackState,
    recenterSignal: Int,
    tileCacheManager: TileCacheManager,
    onSelectPin: (String?) -> Unit,
    onWalkToPoint: (GeoPoint) -> Unit,
    onWalkToPin: (VoicePinUiModel) -> Unit,
    onPlayToggle: (VoicePinUiModel) -> Unit,
    onSeek: (String, Float) -> Unit,
    onAddReply: (String) -> Unit,
    onOpenChain: (String) -> Unit,
    onClaimCoupon: (String) -> Unit,
    onUnlockSecretPin: (String, String) -> Boolean,
    onToggleLike: (VoicePinUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val isDark = c.isDark
    val context = LocalContext.current
    val density = LocalDensity.current

    var cameraCenter by remember { mutableStateOf(userLocation) }
    var zoom by remember { mutableDoubleStateOf(19.0) }
    var userPannedManually by remember { mutableStateOf(false) }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal > 0) {
            cameraCenter = userLocation
            userPannedManually = false
        }
    }

    LaunchedEffect(userLocation) {
        if (!userPannedManually) {
            cameraCenter = userLocation
        }
    }

    // Tile cache keyed by style ("d" for dark_all, "l" for light_all) + z/x/y
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val intZoom = zoom.roundToInt().coerceIn(14, 19)
    val stylePrefix = if (isDark) "d" else "l"

    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep_deg",
    )
    val pulseRadiusFactor by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_wave",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val screenCenterX = widthPx / 2f
        val screenCenterY = heightPx * 0.44f

        val (camWorldX, camWorldY) = GeoUtils.latLngToWorldPx(cameraCenter, zoom)
        val tileSizeWorldPx = 256.0 * 2.0.pow(zoom - intZoom)

        val (camIntWorldX, camIntWorldY) = GeoUtils.latLngToWorldPx(cameraCenter, intZoom.toDouble())
        val halfWInt = (widthPx / 2.0) * (256.0 / tileSizeWorldPx)
        val halfHInt = (heightPx / 2.0) * (256.0 / tileSizeWorldPx)
        val maxTileIndex = (1 shl intZoom) - 1
        val minTx = floor((camIntWorldX - halfWInt) / 256.0).toInt().coerceIn(0, maxTileIndex)
        val maxTx = floor((camIntWorldX + halfWInt) / 256.0).toInt().coerceIn(0, maxTileIndex)
        val minTy = floor((camIntWorldY - halfHInt) / 256.0).toInt().coerceIn(0, maxTileIndex)
        val maxTy = floor((camIntWorldY + halfHInt) / 256.0).toInt().coerceIn(0, maxTileIndex)

        LaunchedEffect(isDark, intZoom, minTx, maxTx, minTy, maxTy) {
            for (tx in minTx..maxTx) {
                for (ty in minTy..maxTy) {
                    val key = "$stylePrefix/$intZoom/$tx/$ty"
                    if (!loadedTiles.containsKey(key)) {
                        tileCacheManager.getFromMemory(intZoom, tx, ty, isDark)?.let {
                            loadedTiles[key] = it
                        } ?: run {
                            val bmp = tileCacheManager.loadTile(intZoom, tx, ty, isDark)
                            if (bmp != null) {
                                loadedTiles[key] = bmp
                            }
                        }
                    }
                }
            }
        }

        val metersPerPx = GeoUtils.metersPerPixel(userLocation.latitude, zoom).coerceAtLeast(0.05)

        fun geoToScreen(point: GeoPoint): Offset {
            val (wx, wy) = GeoUtils.latLngToWorldPx(point, zoom)
            return Offset(
                x = (screenCenterX + (wx - camWorldX)).toFloat(),
                y = (screenCenterY + (wy - camWorldY)).toFloat(),
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("radar_map_canvas")
                .pointerInput(zoom, demoWalkEnabled) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom + kotlin.math.ln(gestureZoom.toDouble()) / kotlin.math.ln(2.0))
                            .coerceIn(15.5, 20.0)
                        val (curWx, curWy) = GeoUtils.latLngToWorldPx(cameraCenter, zoom)
                        cameraCenter = GeoUtils.worldPxToLatLng(curWx - pan.x, curWy - pan.y, zoom)
                        zoom = nextZoom
                        userPannedManually = true
                    }
                }
                .pointerInput(zoom, cameraCenter, demoWalkEnabled) {
                    detectTapGestures { tapOffset ->
                        if (demoWalkEnabled) {
                            val (curWx, curWy) = GeoUtils.latLngToWorldPx(cameraCenter, zoom)
                            val targetPoint = GeoUtils.worldPxToLatLng(
                                curWx + (tapOffset.x - screenCenterX),
                                curWy + (tapOffset.y - screenCenterY),
                                zoom,
                            )
                            onWalkToPoint(targetPoint)
                        } else {
                            onSelectPin(null)
                        }
                    }
                },
        ) {
            // 1. Adaptive Dark / Light street-grid fallback
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.mapGradCenter, c.mapGradMid, c.mapGradEdge),
                    center = Offset(screenCenterX, screenCenterY),
                    radius = size.maxDimension * 0.7f,
                )
            )
            val gridStepPx = (20.0 / metersPerPx).toFloat().coerceAtLeast(36f)
            val startGx = (screenCenterX - (camWorldX % gridStepPx)).toFloat()
            val startGy = (screenCenterY - (camWorldY % gridStepPx)).toFloat()
            var gx = startGx % gridStepPx
            while (gx < size.width) {
                drawLine(
                    color = c.mapGridLine,
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
                gx += gridStepPx
            }
            var gy = startGy % gridStepPx
            while (gy < size.height) {
                drawLine(
                    color = c.mapGridLine,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.dp.toPx(),
                )
                gy += gridStepPx
            }

            // 2. CartoDB Dark Matter / Positron street tiles
            for (tx in minTx..maxTx) {
                for (ty in minTy..maxTy) {
                    val bmp = loadedTiles["$stylePrefix/$intZoom/$tx/$ty"] ?: continue
                    val worldLeft = tx * tileSizeWorldPx
                    val worldTop = ty * tileSizeWorldPx
                    val left = (screenCenterX + (worldLeft - camWorldX)).roundToInt()
                    val top = (screenCenterY + (worldTop - camWorldY)).roundToInt()
                    val dim = tileSizeWorldPx.roundToInt() + 1
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(dim, dim),
                        alpha = if (isDark) 0.92f else 0.96f,
                    )
                }
            }

            // Subtle vignette keeping radar rings crisp
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.mapVignetteCenter, c.mapVignetteMid, c.mapVignetteEdge),
                    center = Offset(screenCenterX, screenCenterY),
                    radius = size.maxDimension * 0.65f,
                )
            )

            // 3. Concentric Distance Rings (10m, 20m unlock, 25m, 50m)
            val userPos = geoToScreen(userLocation)
            val rings = if (isDark) {
                listOf(10.0 to 0.35f, 20.0 to 0.62f, 25.0 to 0.26f, 50.0 to 0.22f)
            } else {
                listOf(10.0 to 0.42f, 20.0 to 0.72f, 25.0 to 0.32f, 50.0 to 0.26f)
            }
            val outerRadiusPx = (50.0 / metersPerPx).toFloat().coerceAtLeast(80f)

            if (liveRadarEnabled) {
                drawCircle(
                    color = c.teal.copy(alpha = (1f - pulseRadiusFactor) * if (isDark) 0.32f else 0.36f),
                    radius = outerRadiusPx * pulseRadiusFactor,
                    center = userPos,
                    style = Stroke(width = 2.dp.toPx()),
                )
                rotate(degrees = sweepAngle, pivot = userPos) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.75f to Color.Transparent,
                            0.92f to c.teal.copy(alpha = if (isDark) 0.14f else 0.12f),
                            1.0f to c.teal.copy(alpha = if (isDark) 0.34f else 0.28f),
                            center = userPos,
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = Offset(userPos.x - outerRadiusPx, userPos.y - outerRadiusPx),
                        size = Size(outerRadiusPx * 2f, outerRadiusPx * 2f),
                    )
                }
            }

            rings.forEach { (meters, alpha) ->
                val rPx = (meters / metersPerPx).toFloat()
                if (rPx in 12f..size.maxDimension * 1.4f) {
                    val isUnlockRing = meters == 20.0
                    drawCircle(
                        color = c.teal.copy(alpha = alpha),
                        radius = rPx,
                        center = userPos,
                        style = Stroke(
                            width = if (isUnlockRing) 1.6.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (isUnlockRing) {
                                PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            } else null,
                        ),
                    )
                }
            }

            // 4. User GPS Blue Dot
            drawCircle(
                color = c.blueGps.copy(alpha = 0.25f),
                radius = 18.dp.toPx(),
                center = userPos,
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = userPos,
            )
            drawCircle(
                color = c.blueGps,
                radius = 6.5.dp.toPx(),
                center = userPos,
            )
        }

        // Distance Ring Labels
        val userScreen = geoToScreen(userLocation)
        listOf(10.0, 25.0, 50.0).forEach { m ->
            val rPx = (m / metersPerPx).toFloat()
            if (rPx in 30f..(heightPx * 0.45f)) {
                Text(
                    text = "${m.toInt()}m",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = c.teal.copy(alpha = if (isDark) 0.72f else 0.9f),
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (userScreen.x + 6f).roundToInt(),
                            y = (userScreen.y - rPx - 14f).roundToInt(),
                        )
                    },
                )
            }
        }

        // 5. Custom Map Pins
        pins.forEach { pin ->
            val pos = geoToScreen(GeoPoint(pin.entity.latitude, pin.entity.longitude))
            if (pos.x in -120f..(widthPx + 120f) && pos.y in -120f..(heightPx + 120f)) {
                val isSelected = selectedPin?.entity?.id == pin.entity.id
                RadarMapPin(
                    pin = pin,
                    isSelected = isSelected,
                    onClick = { onSelectPin(pin.entity.id) },
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (pos.x - with(density) { 64.dp.toPx() }).roundToInt(),
                            y = (pos.y - with(density) { 44.dp.toPx() }).roundToInt(),
                        )
                    },
                )
            }
        }

        // Demo Walk Mode Helper Banner
        AnimatedVisibility(
            visible = demoWalkEnabled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 104.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.surfaceGlass)
                    .border(1.dp, c.orange.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsWalk,
                    contentDescription = null,
                    tint = c.orange,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.demo_walk_banner),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                )
            }
        }

        // Global Osmdroid Map + Recenter GPS Buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 14.dp,
                    bottom = if (selectedPin != null) 340.dp else 108.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(if (isDark) 0.dp else 6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(c.surfaceGlass)
                    .border(1.dp, c.orange.copy(alpha = 0.65f), CircleShape)
                    .testTag("open_global_osmdroid_map_button"),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = {
                        val intent = Intent(context, OsmdroidMapActivity::class.java).apply {
                            putExtra(OsmdroidMapActivity.EXTRA_LAT, userLocation.latitude)
                            putExtra(OsmdroidMapActivity.EXTRA_LNG, userLocation.longitude)
                            putExtra(OsmdroidMapActivity.EXTRA_IS_DARK, isDark)
                        }
                        context.startActivity(intent)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "Open global OpenStreetMap",
                        tint = c.orange,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(if (isDark) 0.dp else 6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(c.surfaceGlass)
                    .border(1.dp, c.borderSubtle, CircleShape)
                    .testTag("recenter_map_button"),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = {
                        cameraCenter = userLocation
                        zoom = 19.0
                        userPannedManually = false
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.cd_recenter_gps),
                        tint = c.teal,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Zoom +/- pills
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = 14.dp,
                    bottom = if (selectedPin != null) 340.dp else 108.dp,
                )
                .shadow(if (isDark) 0.dp else 6.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(c.surfaceGlass)
                .border(1.dp, c.borderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { zoom = (zoom + 0.6).coerceAtMost(20.0) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            }
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(c.borderSubtle),
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable { zoom = (zoom - 0.6).coerceAtLeast(15.5) },
                contentAlignment = Alignment.Center,
            ) {
                Text("−", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            }
        }

        PinDetailCard(
            pin = selectedPin,
            playbackState = playbackState,
            onPlayToggle = onPlayToggle,
            onSeek = onSeek,
            onWalkHere = onWalkToPin,
            onAddReply = onAddReply,
            onOpenChain = onOpenChain,
            onClaimCoupon = onClaimCoupon,
            onUnlockSecretPin = onUnlockSecretPin,
            onToggleLike = onToggleLike,
            onDismiss = { onSelectPin(null) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp),
        )
    }
}

@Composable
private fun RadarMapPin(
    pin: VoicePinUiModel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GoonjTheme.colors
    val entity = pin.entity
    val category = entity.category
    val accent = category.themeColor(c)
    val pinIcon = when (category) {
        PinCategory.STORY -> Icons.Rounded.GraphicEq
        PinCategory.LOCAL_ALERT -> Icons.Rounded.NotificationsActive
        PinCategory.HIDDEN_OFFER -> Icons.Rounded.CardGiftcard
        PinCategory.MUSIC -> Icons.Rounded.MusicNote
        PinCategory.SECRET -> Icons.Rounded.Lock
    }

    Column(
        modifier = modifier
            .width(128.dp)
            .testTag("map_pin_${entity.id}")
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .shadow(
                    elevation = if (c.isDark) 0.dp else 4.dp,
                    shape = RoundedCornerShape(10.dp),
                )
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSelected) c.pinBubbleSelectedBg else c.pinBubbleBg)
                .border(
                    width = if (isSelected) 1.5.dp else 0.9.dp,
                    color = if (isSelected) accent else accent.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 7.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = entity.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${GeoUtils.formatDistance(pin.distanceMeters)} · ${GeoUtils.formatExpiry(entity.expiresAtMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = if (pin.isAccessible) c.teal else c.textSecondary,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(if (isSelected) 40.dp else 34.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(if (isSelected) 40.dp else 32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isSelected) 0.30f else 0.18f)),
            )
            Box(
                modifier = Modifier
                    .size(if (isSelected) 30.dp else 26.dp)
                    .shadow(if (c.isDark) 8.dp else 4.dp, CircleShape, ambientColor = accent, spotColor = accent)
                    .clip(CircleShape)
                    .background(c.pinOrbBg)
                    .border(2.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = pinIcon,
                    contentDescription = entity.title,
                    tint = accent,
                    modifier = Modifier.size(if (isSelected) 16.dp else 14.dp),
                )
            }
            if (category == PinCategory.HIDDEN_OFFER) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(c.gold)
                        .border(1.dp, c.bg, CircleShape),
                )
            }
        }
    }
}
