package com.safecampus.dut.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safecampus.dut.R
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.data.repo.ThemeMode

val Navy = Color(0xFF0B1B33)
val NavyLight = Color(0xFF1C3358)
val NavyBright = Color(0xFF2A4A86)
val SosRed = Color(0xFFE5383B)
val SosRedDark = Color(0xFFB3191C)
val Amber = Color(0xFFF2A93B)
val Safe = Color(0xFF2BA36B)
val Info = Color(0xFF3A7BD5)

private val Light = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE7FA),
    onPrimaryContainer = Navy,
    secondary = Color(0xFF3A5A8C),
    secondaryContainer = Color(0xFFDDE7FA),
    onSecondaryContainer = Navy,
    tertiary = Safe,
    error = SosRed,
    errorContainer = Color(0xFFFDE3E3),
    onErrorContainer = SosRedDark,
    background = Color(0xFFF3F5FA),
    surface = Color(0xFFF3F5FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEBEFF6),
    surfaceVariant = Color(0xFFE6EBF3),
    onSurfaceVariant = Color(0xFF5A6578),
    outline = Color(0xFF8792A6),
    outlineVariant = Color(0xFFDCE2EC),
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

/** Plus Jakarta Sans (variable font, SIL OFL), bundled in res/font. */
private fun jakarta(weight: FontWeight) = Font(
    R.font.plus_jakarta_sans, weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Jakarta = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map(::jakarta),
)

private val AppTypography = Typography().let { t ->
    fun TextStyle.j(weight: FontWeight? = null, spacing: Float? = null) =
        copy(fontFamily = Jakarta, fontWeight = weight ?: fontWeight, letterSpacing = spacing?.sp ?: letterSpacing)
    t.copy(
        displayLarge = t.displayLarge.j(FontWeight.ExtraBold, -1f),
        displayMedium = t.displayMedium.j(FontWeight.ExtraBold, -0.5f),
        displaySmall = t.displaySmall.j(FontWeight.Bold, -0.5f),
        headlineLarge = t.headlineLarge.j(FontWeight.ExtraBold, -0.5f),
        headlineMedium = t.headlineMedium.j(FontWeight.ExtraBold, -0.5f),
        headlineSmall = t.headlineSmall.j(FontWeight.Bold, -0.3f),
        titleLarge = t.titleLarge.j(FontWeight.Bold, -0.2f),
        titleMedium = t.titleMedium.j(FontWeight.Bold, 0f),
        titleSmall = t.titleSmall.j(FontWeight.Bold, 0f),
        bodyLarge = t.bodyLarge.j(spacing = 0.1f),
        bodyMedium = t.bodyMedium.j(spacing = 0.1f),
        bodySmall = t.bodySmall.j(spacing = 0.25f),
        labelLarge = t.labelLarge.j(FontWeight.Bold, 0.1f),
        labelMedium = t.labelMedium.j(FontWeight.SemiBold, 0.2f),
        labelSmall = t.labelSmall.j(FontWeight.SemiBold, 0.2f),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SafeCampusTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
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

