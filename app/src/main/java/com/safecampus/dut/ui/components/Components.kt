package com.safecampus.dut.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CarCrash
import androidx.compose.material.icons.filled.Flood
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safecampus.dut.data.model.AlertCategory
import com.safecampus.dut.data.model.IncidentCategory
import com.safecampus.dut.data.model.IncidentStatus
import com.safecampus.dut.data.model.Severity
import com.safecampus.dut.ui.theme.SosRed
import com.safecampus.dut.ui.theme.SosRedDark
import com.safecampus.dut.ui.theme.color
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun SeverityPill(severity: Severity) = Pill(severity.label, severity.color())

@Composable
fun StatusPill(status: IncidentStatus) = Pill(status.label, status.color())

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val shape = RoundedCornerShape(18.dp)
    val border = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.then(border), shape = shape, colors = colors) { Column(Modifier.padding(16.dp), content = content) }
    } else {
        Card(modifier = modifier.then(border), shape = shape, colors = colors) { Column(Modifier.padding(16.dp), content = content) }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 40.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

fun AlertCategory.icon(): ImageVector = when (this) {
    AlertCategory.LOCKDOWN -> Icons.Filled.Lock
    AlertCategory.FIRE -> Icons.Filled.LocalFireDepartment
    AlertCategory.MEDICAL -> Icons.Filled.LocalHospital
    AlertCategory.CRIME -> Icons.Filled.Warning
    AlertCategory.PROTEST -> Icons.Filled.Groups
    AlertCategory.WEATHER -> Icons.Filled.Flood
    AlertCategory.POWER -> Icons.Filled.Bolt
    AlertCategory.GENERAL -> Icons.Filled.Campaign
}

fun IncidentCategory.icon(): ImageVector = when (this) {
    IncidentCategory.THEFT -> Icons.Filled.MoneyOff
    IncidentCategory.ASSAULT -> Icons.Filled.FrontHand
    IncidentCategory.HARASSMENT -> Icons.Filled.ReportProblem
    IncidentCategory.SUSPICIOUS -> Icons.Filled.Visibility
    IncidentCategory.VANDALISM -> Icons.Filled.Handyman
    IncidentCategory.MEDICAL -> Icons.Filled.LocalHospital
    IncidentCategory.FIRE -> Icons.Filled.LocalFireDepartment
    IncidentCategory.ACCIDENT -> Icons.Filled.CarCrash
    IncidentCategory.SUBSTANCE -> Icons.Filled.LocalBar
    IncidentCategory.OTHER -> Icons.Filled.Info
}

fun guideIcon(key: String): ImageVector = when (key) {
    "lock" -> Icons.Filled.Lock
    "fire" -> Icons.Filled.LocalFireDepartment
    "medical" -> Icons.Filled.LocalHospital
    "night" -> Icons.Filled.NightsStay
    "theft" -> Icons.Filled.MoneyOff
    "gbv" -> Icons.Filled.Shield
    "protest" -> Icons.Filled.Groups
    "weather" -> Icons.Filled.Flood
    "power" -> Icons.Filled.Bolt
    "mental" -> Icons.Filled.Psychology
    "walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
    else -> Icons.Filled.HealthAndSafety
}

/** A read-only text field that opens a menu of [options]. */
@Composable
fun <T> Dropdown(
    label: String,
    selected: T?,
    options: List<T>,
    display: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose",
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = selected?.let(display) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        // Transparent layer on top so a tap anywhere on the field opens the menu.
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(4.dp))
                .clickable { open = true }
                .semantics { contentDescription = "$label: ${selected?.let(display) ?: placeholder}" },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(display(option)) }, onClick = { onSelect(option); open = false })
            }
        }
    }
}

/**
 * The big SOS button. It must be held for [holdMillis] (a ring fills while held) so it can't be pressed by
 * accident in a pocket; letting go early cancels.
 */
@Composable
fun SosHoldButton(onActivated: () -> Unit, modifier: Modifier = Modifier, size: Dp = 180.dp, holdMillis: Int = 1200) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var job by remember { mutableStateOf<Job?>(null) }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(1f, 1.12f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse), label = "ring")

    Box(
        modifier
            .size(size * 1.18f)
            .semantics {
                contentDescription = "SOS panic button. Press and hold to call for help."
                onClick(label = "Activate SOS") { onActivated(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    job = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onActivated()
                        progress.snapTo(0f)
                    }
                    waitForUpOrCancellation()
                    if (progress.value < 1f) {
                        job?.cancel()
                        scope.launch { progress.animateTo(0f, tween(200)) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).scale(ring).clip(CircleShape).background(SosRed.copy(alpha = 0.18f)))
        Box(
            Modifier.size(size * 0.86f).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(SosRed, SosRedDark))),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SOS", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black)
                Text("Hold for help", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium)
            }
        }
        Canvas(Modifier.size(size * 0.94f)) {
            if (progress.value > 0f) {
                drawArc(Color.White, -90f, 360f * progress.value, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

/** Horizontal bars with a label and count, for the analytics dashboard. */
@Composable
fun BarList(items: List<Pair<String, Int>>, color: Color, modifier: Modifier = Modifier) {
    val max = (items.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, value) ->
            Column {
                Row {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$value", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(value.toFloat() / max).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
                }
            }
        }
    }
}

/** Vertical column chart; [labels] are drawn under the columns. */
@Composable
fun ColumnChart(values: IntArray, labels: List<String>, color: Color, modifier: Modifier = Modifier, highlight: Int? = null) {
    val max = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val gap = 4.dp.toPx()
            val w = (size.width - gap * (values.size - 1)) / values.size
            values.forEachIndexed { i, v ->
                val x = i * (w + gap)
                drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(3.dp.toPx()))
                val h = size.height * v / max
                if (v > 0) drawRoundRect(if (highlight == i) SosRed else color, Offset(x, size.height - h), Size(w, h), CornerRadius(3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            labels.forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = color.copy(alpha = 0.12f)) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun FullScreenCenter(content: @Composable () -> Unit) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
