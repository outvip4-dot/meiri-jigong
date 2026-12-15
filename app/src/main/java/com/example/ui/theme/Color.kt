package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.WorkDuration

// Warm Craftsman Ledger Palette — Light
val ForestPrimary = Color(0xFF13542C)
val OnForestPrimary = Color(0xFFFFFFFF)
val ForestPrimaryContainer = Color(0xFFD6EEDB)
val OnForestPrimaryContainer = Color(0xFF062914)

val SageSecondary = Color(0xFF426752)
val OnSageSecondary = Color(0xFFFFFFFF)
val SageSecondaryContainer = Color(0xFFD3E7DA)
val OnSageSecondaryContainer = Color(0xFF102A1C)

val AmberTertiary = Color(0xFFB45309)
val OnAmberTertiary = Color(0xFFFFFFFF)
val AmberTertiaryContainer = Color(0xFFFEF3C7)
val OnAmberTertiaryContainer = Color(0xFF451A03)

val WarmPaperBackground = Color(0xFFFAF8F3)
val WarmInkOnBackground = Color(0xFF191D1A)
val IvorySurface = Color(0xFFFFFFFF)
val WarmSurfaceVariant = Color(0xFFF0ECE1)
val WarmOnSurfaceVariant = Color(0xFF535952)
val WarmOutline = Color(0xFFD7D1C4)
val WarmOutlineVariant = Color(0xFFE9E4D8)

val CoralError = Color(0xFFB91C1C)
val OnCoralError = Color(0xFFFFFFFF)
val CoralErrorContainer = Color(0xFFFEE2E2)
val OnCoralErrorContainer = Color(0xFF450A0A)

// Warm Craftsman Ledger Palette — Dark
val DarkForestPrimary = Color(0xFF7ED49B)
val DarkOnForestPrimary = Color(0xFF04391B)
val DarkForestPrimaryContainer = Color(0xFF0E4725)
val DarkOnForestPrimaryContainer = Color(0xFFD6EEDB)

val DarkSageSecondary = Color(0xFFA7CCB4)
val DarkOnSageSecondary = Color(0xFF163725)
val DarkSageSecondaryContainer = Color(0xFF2B4E3A)
val DarkOnSageSecondaryContainer = Color(0xFFD3E7DA)

val DarkAmberTertiary = Color(0xFFFBBF24)
val DarkOnAmberTertiary = Color(0xFF451A03)
val DarkAmberTertiaryContainer = Color(0xFF6B3406)
val DarkOnAmberTertiaryContainer = Color(0xFFFEF3C7)

val DarkPaperBackground = Color(0xFF101512)
val DarkInkOnBackground = Color(0xFFE7EAE5)
val DarkCardSurface = Color(0xFF181F1B)
val DarkSurfaceVariant = Color(0xFF242D28)
val DarkOnSurfaceVariant = Color(0xFFB5BEB7)
val DarkOutline = Color(0xFF3E4841)
val DarkOutlineVariant = Color(0xFF2B342E)

data class DurationColors(
    val container: Color,
    val content: Color,
    val accent: Color,
)

fun WorkDuration.colors(isDark: Boolean): DurationColors = when (this) {
    WorkDuration.HALF_DAY -> if (isDark) {
        DurationColors(Color(0xFF1B3A40), Color(0xFF99E2EC), Color(0xFF38BDF8))
    } else {
        DurationColors(Color(0xFFE0F2FE), Color(0xFF075985), Color(0xFF0284C7))
    }

    WorkDuration.FULL_DAY -> if (isDark) {
        DurationColors(Color(0xFF0E4725), Color(0xFFA7F3D0), Color(0xFF34D399))
    } else {
        DurationColors(Color(0xFFD8F3DC), Color(0xFF13542C), Color(0xFF16A34A))
    }

    WorkDuration.ONE_HALF_DAY -> if (isDark) {
        DurationColors(Color(0xFF5C3408), Color(0xFFFDE68A), Color(0xFFFBBF24))
    } else {
        DurationColors(Color(0xFFFEF3C7), Color(0xFF92400E), Color(0xFFD97706))
    }

    WorkDuration.DOUBLE_DAY -> if (isDark) {
        DurationColors(Color(0xFF5C221A), Color(0xFFFECACA), Color(0xFFF87171))
    } else {
        DurationColors(Color(0xFFFFEDD5), Color(0xFF9A3412), Color(0xFFEA580C))
    }
}

fun customDurationColors(isDark: Boolean): DurationColors = if (isDark) {
    DurationColors(Color(0xFF3B244B), Color(0xFFE9D5FF), Color(0xFFC084FC))
} else {
    DurationColors(Color(0xFFF3E8FF), Color(0xFF6B21A8), Color(0xFF9333EA))
}

fun workDaysColors(days: Double, isDark: Boolean): DurationColors =
    WorkDuration.fromDays(days)?.colors(isDark) ?: customDurationColors(isDark)
