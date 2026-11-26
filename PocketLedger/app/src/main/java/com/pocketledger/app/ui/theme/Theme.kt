package com.pocketledger.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BrandPrimary = Color(0xFF0F766E)
val BrandPrimaryDark = Color(0xFF14B8A6)

val ExpenseColor = Color(0xFFDC2626)
val IncomeColor = Color(0xFF059669)
val WarningColor = Color(0xFFD97706)

@Immutable
data class LedgerColors(
    val brandAccent: Color,
    val summaryCardBg: Color,
    val expense: Color,
    val expenseSoftBg: Color,
    val income: Color,
    val incomeSoftBg: Color,
    val warning: Color,
    val warningSoftBg: Color,
    val warningText: Color,
    val textSecondary: Color,
    val metricTileBg: Color,
    val metricTileOnAlertBg: Color
)

private val LightLedgerColors = LedgerColors(
    brandAccent = Color(0xFF0F766E),
    summaryCardBg = Color(0xFF0F766E),
    expense = Color(0xFFDC2626),
    expenseSoftBg = Color(0xFFFEE2E2),
    income = Color(0xFF059669),
    incomeSoftBg = Color(0xFFD1FAE5),
    warning = Color(0xFFD97706),
    warningSoftBg = Color(0xFFFEF3C7),
    warningText = Color(0xFF92400E),
    textSecondary = Color(0xFF64748B),
    metricTileBg = Color(0xFFF4F7F6),
    metricTileOnAlertBg = Color(0xB8FFFFFF)
)

private val DarkLedgerColors = LedgerColors(
    brandAccent = Color(0xFF2DD4BF),
    summaryCardBg = Color(0xFF115E59),
    expense = Color(0xFFF87171),
    expenseSoftBg = Color(0xFF3F1D24),
    income = Color(0xFF34D399),
    incomeSoftBg = Color(0xFF13382E),
    warning = Color(0xFFFBBF24),
    warningSoftBg = Color(0xFF3B2C12),
    warningText = Color(0xFFFDE68A),
    textSecondary = Color(0xFF94A3B8),
    metricTileBg = Color(0xFF0F172A),
    metricTileOnAlertBg = Color(0x550F172A)
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF64748B),
    error = Color(0xFFDC2626)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFF87171)
)

@Composable
fun PocketLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
