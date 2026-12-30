package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

// Legacy neon dark constants preserved for reference & PinCategory defaults
val GoonjBg = Color(0xFF0B111A)
val GoonjSurface = Color(0xFF101926)
val GoonjSurfaceElevated = Color(0xFF162235)
val GoonjSurfaceGlass = Color(0xD9101A29)
val GoonjSurfaceCard = Color(0xCC131F31)
val GoonjBorderSubtle = Color(0x1FFFFFFF)
val GoonjBorderStrong = Color(0x33FFFFFF)

val GoonjTeal = Color(0xFF2DD4BF)
val GoonjTealDim = Color(0xFF14B8A6)
val GoonjOrange = Color(0xFFF97316)
val GoonjOrangeWarm = Color(0xFFFB923C)
val GoonjGold = Color(0xFFFBBF24)
val GoonjPurple = Color(0xFFA855F7)
val GoonjCyan = Color(0xFF38BDF8)
val GoonjEmerald = Color(0xFF10B981)
val GoonjBlueGps = Color(0xFF3B82F6)
val GoonjRose = Color(0xFFF43F5E)

val GoonjTextPrimary = Color(0xFFF1F5F9)
val GoonjTextSecondary = Color(0xFF94A3B8)
val GoonjTextMuted = Color(0xFF64748B)

@Immutable
data class GoonjColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val surfaceCard: Color,
    val cardDeepStart: Color,
    val cardDeepEnd: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val teal: Color,
    val tealDim: Color,
    val orange: Color,
    val gold: Color,
    val purple: Color,
    val cyan: Color,
    val emerald: Color,
    val blueGps: Color,
    val rose: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAccent: Color,
    val topScrimStart: Color,
    val topScrimMid: Color,
    val navDockBg: Color,
    val toastBg: Color,
    val couponBgMid: Color,
    val onGold: Color,
    val replyBg: Color,
    val pinBubbleBg: Color,
    val pinBubbleSelectedBg: Color,
    val pinOrbBg: Color,
    val profileGradStart: Color,
    val profileGradEnd: Color,
    val bannerScrimStart: Color,
    val bannerScrimMid: Color,
    val mapGradCenter: Color,
    val mapGradMid: Color,
    val mapGradEdge: Color,
    val mapGridLine: Color,
    val mapVignetteCenter: Color,
    val mapVignetteMid: Color,
    val mapVignetteEdge: Color,
    val waveformInactive: Color,
    val waveformInactiveLocked: Color,
    val lockedPillBg: Color,
    val chipNeutralBg: Color,
    val statusPillBg: Color,
    val discoverBannerScrimText: Color,
)

// Exact existing neon dark palette preserved intact
val DarkGoonjColors = GoonjColors(
    isDark = true,
    bg = Color(0xFF0B111A),
    surface = Color(0xFF101926),
    surfaceElevated = Color(0xFF162235),
    surfaceGlass = Color(0xD9101A29),
    surfaceCard = Color(0xCC131F31),
    cardDeepStart = Color(0xF5111C2D),
    cardDeepEnd = Color(0xF50C1420),
    borderSubtle = Color(0x1FFFFFFF),
    borderStrong = Color(0x33FFFFFF),
    teal = Color(0xFF2DD4BF),
    tealDim = Color(0xFF14B8A6),
    orange = Color(0xFFF97316),
    gold = Color(0xFFFBBF24),
    purple = Color(0xFFA855F7),
    cyan = Color(0xFF38BDF8),
    emerald = Color(0xFF10B981),
    blueGps = Color(0xFF3B82F6),
    rose = Color(0xFFF43F5E),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    onAccent = Color(0xFF07131A),
    topScrimStart = Color(0xEE0B111A),
    topScrimMid = Color(0xAA0B111A),
    navDockBg = Color(0xE60F1826),
    toastBg = Color(0xF0102031),
    couponBgMid = Color(0xFF1D1A10),
    onGold = Color(0xFF141005),
    replyBg = Color(0xFF0E1826),
    pinBubbleBg = Color(0xD90C1421),
    pinBubbleSelectedBg = Color(0xF5122234),
    pinOrbBg = Color(0xFF0E1724),
    profileGradStart = Color(0xFF14243A),
    profileGradEnd = Color(0xFF0E1724),
    bannerScrimStart = Color(0xEE09111C),
    bannerScrimMid = Color(0x9909111C),
    mapGradCenter = Color(0xFF101D2E),
    mapGradMid = Color(0xFF0B111A),
    mapGradEdge = Color(0xFF070C12),
    mapGridLine = Color(0xFF162538),
    mapVignetteCenter = Color(0x180B111A),
    mapVignetteMid = Color(0x660B111A),
    mapVignetteEdge = Color(0xAA0B111A),
    waveformInactive = Color(0x29FFFFFF),
    waveformInactiveLocked = Color(0x40FFFFFF),
    lockedPillBg = Color(0xE60B111A),
    chipNeutralBg = Color(0x0FFFFFFF),
    statusPillBg = Color(0xEE112233),
    discoverBannerScrimText = Color(0xFFF1F5F9),
)

// Clean, airy, high-contrast Light palette
val LightGoonjColors = GoonjColors(
    isDark = false,
    bg = Color(0xFFF2F6FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEAF1F8),
    surfaceGlass = Color(0xEBFFFFFF),
    surfaceCard = Color(0xF5FFFFFF),
    cardDeepStart = Color(0xFAFFFFFF),
    cardDeepEnd = Color(0xFAF4F8FC),
    borderSubtle = Color(0x1A0F172A),
    borderStrong = Color(0x330F172A),
    teal = Color(0xFF0D9488),
    tealDim = Color(0xFF0F766E),
    orange = Color(0xFFEA580C),
    gold = Color(0xFFD97706),
    purple = Color(0xFF7E22CE),
    cyan = Color(0xFF0284C7),
    emerald = Color(0xFF059669),
    blueGps = Color(0xFF2563EB),
    rose = Color(0xFFE11D48),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    onAccent = Color(0xFFFFFFFF),
    topScrimStart = Color(0xF2F2F6FB),
    topScrimMid = Color(0xCCF2F6FB),
    navDockBg = Color(0xF2FFFFFF),
    toastBg = Color(0xFAFFFFFF),
    couponBgMid = Color(0xFFFFFBEB),
    onGold = Color(0xFFFFFFFF),
    replyBg = Color(0xFFF1F5F9),
    pinBubbleBg = Color(0xF2FFFFFF),
    pinBubbleSelectedBg = Color(0xFFFFFFFF),
    pinOrbBg = Color(0xFFFFFFFF),
    profileGradStart = Color(0xFFFFFFFF),
    profileGradEnd = Color(0xFFE6F4F3),
    bannerScrimStart = Color(0xF00B1626),
    bannerScrimMid = Color(0x9E0B1626),
    mapGradCenter = Color(0xFFF8FBFF),
    mapGradMid = Color(0xFFEDF2F8),
    mapGradEdge = Color(0xFFE2E9F2),
    mapGridLine = Color(0xFFD5DFEB),
    mapVignetteCenter = Color(0x00F2F6FB),
    mapVignetteMid = Color(0x28F2F6FB),
    mapVignetteEdge = Color(0x66DCE6F2),
    waveformInactive = Color(0x260F172A),
    waveformInactiveLocked = Color(0x380F172A),
    lockedPillBg = Color(0xF5FFFFFF),
    chipNeutralBg = Color(0x120F172A),
    statusPillBg = Color(0xF50F172A),
    discoverBannerScrimText = Color(0xFFF8FAFC),
)
