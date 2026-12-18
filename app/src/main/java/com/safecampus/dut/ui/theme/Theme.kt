package com.safecampus.dut.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.ThemeMode

val Navy = Color(0xFF0B1B33)
val NavyLight = Color(0xFF1C3358)
val SosRed = Color(0xFFE5383B)
val SosRedDark = Color(0xFFB3191C)
val Amber = Color(0xFFF2A93B)
val Safe = Color(0xFF2BA36B)
val Info = Color(0xFF3A7BD5)

private val Light = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6F7),
    onPrimaryContainer = Navy,
    secondary = Color(0xFF3A5A8C),
    secondaryContainer = Color(0xFFE3EAF5),
    onSecondaryContainer = Navy,
    tertiary = Safe,
    error = SosRed,
    errorContainer = Color(0xFFFDE3E3),
    onErrorContainer = SosRedDark,
    background = Color(0xFFF5F7FB),
    surface = Color(0xFFF5F7FB),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDF1F7),
    surfaceVariant = Color(0xFFE6EBF3),
    outlineVariant = Color(0xFFD5DCE7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9DBAF0),
    onPrimary = Navy,
    primaryContainer = NavyLight,
    onPrimaryContainer = Color(0xFFDCE6F7),
    secondary = Color(0xFFAFC3E6),
    secondaryContainer = Color(0xFF223A60),
    onSecondaryContainer = Color(0xFFDCE6F7),
    tertiary = Color(0xFF5FD39A),
    error = Color(0xFFFF6B6E),
    errorContainer = Color(0xFF5C1416),
    onErrorContainer = Color(0xFFFFDADA),
    background = Color(0xFF07111F),
    surface = Color(0xFF07111F),
    surfaceContainer = Color(0xFF0F1D33),
    surfaceContainerLow = Color(0xFF0D192C),
    surfaceContainerHigh = Color(0xFF16263F),
    surfaceVariant = Color(0xFF1A2B45),
    outlineVariant = Color(0xFF2A3B57),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun SafeCampusTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}

fun Severity.color(): Color = when (this) {
    Severity.INFO -> Info
    Severity.ADVISORY -> Color(0xFF6C7A93)
    Severity.WARNING -> Amber
    Severity.CRITICAL -> SosRed
}

fun IncidentStatus.color(): Color = when (this) {
    IncidentStatus.SUBMITTED -> Color(0xFF6C7A93)
    IncidentStatus.ACKNOWLEDGED -> Info
    IncidentStatus.INVESTIGATING -> Amber
    IncidentStatus.RESOLVED -> Safe
    IncidentStatus.DISMISSED -> Color(0xFF8A94A6)
}

val MonoNumber = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold)
