package com.example.map

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.theme.GoonjTheme
import com.example.ui.theme.ThemeMode
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

/**
 * Standalone Activity displaying an interactive global OpenStreetMap via Osmdroid.
 * Supports pinch-to-zoom, pan, live GPS blue dot overlay, and app-private tile caching.
 */
class OsmdroidMapActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Osmdroid user agent & app-private cache (no legacy storage permission needed)
        val osmConfig = Configuration.getInstance()
        osmConfig.load(
            applicationContext,
            getSharedPreferences("osmdroid_prefs", MODE_PRIVATE),
        )
        osmConfig.userAgentValue = packageName
        osmConfig.osmdroidBasePath = File(filesDir, "osmdroid").apply { mkdirs() }
        osmConfig.osmdroidTileCache = File(cacheDir, "osmdroid_tiles").apply { mkdirs() }

        val initialLat = intent.getDoubleExtra(EXTRA_LAT, GeoUtils.KORAMANGALA_DEFAULT.latitude)
        val initialLng = intent.getDoubleExtra(EXTRA_LNG, GeoUtils.KORAMANGALA_DEFAULT.longitude)
        val useDark = intent.getBooleanExtra(EXTRA_IS_DARK, true)

        enableEdgeToEdge()
        setContent {
            GoonjTheme(themeMode = if (useDark) ThemeMode.DARK else ThemeMode.LIGHT) {
                OsmdroidGlobalMapContent(
                    initialLat = initialLat,
                    initialLng = initialLng,
                    onBack = { finish() },
                )
            }
        }
    }

    companion object {
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"
        const val EXTRA_IS_DARK = "extra_is_dark"
    }
}

@Composable
private fun OsmdroidGlobalMapContent(
    initialLat: Double,
    initialLng: Double,
    onBack: () -> Unit,
) {
    val c = GoonjTheme.colors
    val context = LocalContext.current
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var locationOverlayRef by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            locationOverlayRef?.enableMyLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            locationOverlayRef?.disableMyLocation()
            mapViewRef?.onPause()
            mapViewRef?.onDetach()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("osmdroid_global_map_view"),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    minZoomLevel = 2.0
                    maxZoomLevel = 19.0
                    isTilesScaledToDpi = true

                    // Start at a global overview zoom so users can explore the entire world
                    controller.setZoom(3.2)
                    val startPoint = OsmGeoPoint(initialLat, initialLng)
                    controller.setCenter(startPoint)

                    // Optional marker showing the user's current radar anchor
                    val anchorMarker = Marker(this).apply {
                        position = startPoint
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = "Goonj Local Anchor"
                    }
                    overlays.add(anchorMarker)

                    // Live GPS location overlay
                    val myLocationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this).apply {
                        if (hasLocationPermission) enableMyLocation()
                    }
                    overlays.add(myLocationOverlay)

                    onResume()
                    mapViewRef = this
                    locationOverlayRef = myLocationOverlay
                }
            },
            update = { view ->
                if (hasLocationPermission) {
                    locationOverlayRef?.enableMyLocation()
                }
                view.invalidate()
            },
        )

        // Top Bar overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.surfaceGlass)
                    .border(1.dp, c.borderSubtle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("osmdroid_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = c.textPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.surfaceGlass)
                    .border(1.dp, c.teal.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Public, null, tint = c.teal, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Global Map · OpenStreetMap",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                )
            }
        }

        // Recenter to User / Anchor FAB
        FloatingActionButton(
            onClick = {
                val map = mapViewRef ?: return@FloatingActionButton
                val myLoc = locationOverlayRef?.myLocation
                val target = myLoc ?: OsmGeoPoint(initialLat, initialLng)
                map.controller.animateTo(target, 15.0, 700L)
            },
            containerColor = c.teal,
            contentColor = c.onAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 32.dp)
                .testTag("osmdroid_recenter_fab"),
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = "Center on my location",
            )
        }
    }
}
