package com.ikshana.vikiran.ui.components

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.DashboardState
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.ui.shouldOfferReport
import com.ikshana.vikiran.ui.theme.HighColor
import com.ikshana.vikiran.domain.SourceCategory
import com.ikshana.vikiran.domain.ExposureStandard
import com.ikshana.vikiran.ui.StandardToggle
import com.ikshana.vikiran.ui.format.formatPlainPercent
import com.ikshana.vikiran.ui.gaugeFraction
import com.ikshana.vikiran.ui.zoneNameRes
import com.ikshana.vikiran.ui.theme.ModerateColor
import com.ikshana.vikiran.ui.theme.NormalColor
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun motionReduced(): Boolean {
    val context = LocalContext.current
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return scale == 0f
}

@Composable
fun ZoneGlow(zone: ExposureZone, visible: Boolean) {
    val reduced = motionReduced()
    val dark = isSystemInDarkTheme()
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 700),
        label = "zone-glow",
    )
    val tint = zoneColor(zone)
    val top = if (dark) 0.42f else 0.30f
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .then(Modifier),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tint.copy(alpha = top),
                        tint.copy(alpha = top * 0.35f),
                        Color.Transparent,
                    ),
                ),
            )
        }
    }
}

@Composable
fun PulsingReadingButton(onClick: () -> Unit) {
    if (motionReduced()) {
        ReadingButton(onClick = onClick, scale = 1f, glow = 0.35f)
    } else {
        BreathingReadingButton(onClick)
    }
}

@Composable
private fun BreathingReadingButton(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "invite")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "invite-scale",
    )
    val glow by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "invite-glow",
    )
    ReadingButton(onClick = onClick, scale = scale, glow = glow)
}

@Composable
private fun ReadingButton(onClick: () -> Unit, scale: Float, glow: Float) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(92.dp)) {
            val side = 8.dp.toPx()
            val spread = 5.dp.toPx() * glow.coerceIn(0.25f, 1f)
            val top = 18.dp.toPx()
            val height = size.height - top * 2
            val corner = height / 2f
            drawRoundRect(
                color = primary.copy(alpha = 0.18f * glow),
                topLeft = Offset(side - spread, top - spread),
                size = Size(size.width - (side - spread) * 2, height + spread * 2),
                cornerRadius = CornerRadius(corner + spread, corner + spread),
            )
            drawRoundRect(
                color = primary.copy(alpha = 0.30f * glow),
                topLeft = Offset(side, top),
                size = Size(size.width - side * 2, height),
                cornerRadius = CornerRadius(corner, corner),
            )
        }
        Button(
            onClick = onClick,
            shape = shape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 18.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            Text(
                text = stringResource(R.string.get_my_reading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
fun IdleRadar(modifier: Modifier = Modifier.fillMaxWidth().height(210.dp)) {
    val reduced = motionReduced()
    if (reduced) {
        RadarFace(
            sweep = -90f,
            pulse = 0.4f,
            animateRings = false,
            showSweep = false,
            modifier = modifier,
        )
    } else {
        SlowIdleRadar(modifier)
    }
}

@Composable
private fun SlowIdleRadar(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "idle-radar")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "idle-rings",
    )
    RadarFace(
        sweep = -90f,
        pulse = pulse,
        animateRings = true,
        showSweep = false,
        modifier = modifier,
    )
}

@Composable
fun RadarScan(state: DashboardState) {
    if (motionReduced()) {
        RadarFace(sweep = -90f, pulse = 0.65f, animateRings = false)
    } else {
        AnimatedRadarFace()
    }
    SourceChecklist(state, motionReduced())
}

@Composable
private fun AnimatedRadarFace() {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "sweep",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "rings",
    )
    RadarFace(sweep = sweep, pulse = pulse, animateRings = true)
}

@Composable
private fun RadarFace(
    sweep: Float,
    pulse: Float,
    animateRings: Boolean,
    showSweep: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth().height(210.dp),
) {
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = min(size.width, size.height) / 2f * 0.86f
            for (ring in 1..3) {
                drawCircle(
                    color = accent.copy(alpha = 0.16f),
                    radius = maxR * ring / 3f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            if (animateRings) {
                repeat(3) { index ->
                    val t = (pulse + index / 3f) % 1f
                    drawCircle(
                        color = accent.copy(alpha = (1f - t) * 0.5f),
                        radius = maxR * t,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            }
            if (showSweep) {
                val canvasSweep = sweep - 90f
                drawArc(
                    color = accent.copy(alpha = 0.22f),
                    startAngle = canvasSweep - 26f,
                    sweepAngle = 26f,
                    useCenter = true,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2f, maxR * 2f),
                )
                val radians = Math.toRadians(canvasSweep.toDouble())
                val tip = Offset(
                    center.x + maxR * cos(radians).toFloat(),
                    center.y + maxR * sin(radians).toFloat(),
                )
                drawLine(
                    color = accent,
                    start = center,
                    end = tip,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color = accent, radius = 6.dp.toPx(), center = center)
        }
        Icon(
            imageVector = Icons.Rounded.Smartphone,
            contentDescription = null,
            tint = onSurface,
            modifier = Modifier.size(28.dp),
        )
    }
}

private data class SourceCue(val label: String, val found: Boolean)

@Composable
private fun SourceChecklist(state: DashboardState, reduced: Boolean) {
    val cues = listOf(
        SourceCue(stringResource(R.string.wifi), state.sources.any { it.category == SourceCategory.WIFI }),
        SourceCue(stringResource(R.string.bluetooth), state.sources.any { it.category == SourceCategory.BLUETOOTH }),
        SourceCue(stringResource(R.string.towers), state.sources.any { it.category == SourceCategory.CELLULAR }),
        SourceCue(stringResource(R.string.your_phone), true),
    )
    var shown by remember { mutableIntStateOf(if (reduced) cues.size else 0) }
    LaunchedEffect(reduced) {
        if (reduced) {
            shown = cues.size
            return@LaunchedEffect
        }
        cues.indices.forEach { index ->
            delay(if (index == 0) 450L else 700L)
            shown = index + 1
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cues.forEachIndexed { index, cue ->
            val visible = index < shown
            val alpha by animateFloatAsState(
                targetValue = if (visible) 1f else 0f,
                animationSpec = tween(if (reduced) 0 else 320),
                label = "cue-$index",
            )
            Row(
                modifier = Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (visible && cue.found) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = NormalColor,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    val ring = onMuted(visible)
                    Canvas(Modifier.size(22.dp)) {
                        drawCircle(
                            color = ring,
                            radius = size.minDimension / 2f - 2.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }
                Text(
                    text = cue.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (visible && cue.found) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun onMuted(visible: Boolean): Color {
    val base = MaterialTheme.colorScheme.onSurfaceVariant
    return if (visible) base.copy(alpha = 0.7f) else base.copy(alpha = 0.25f)
}

@Composable
fun ResultReveal(
    state: DashboardState,
    message: String,
    onDetails: () -> Unit,
    onAgain: () -> Unit,
    onStandard: (com.ikshana.vikiran.domain.ExposureStandard) -> Unit,
) {
    val reduced = motionReduced()
    val view = LocalView.current
    val target = gaugeFraction(state.combinedPercent)
    val needle = remember { androidx.compose.animation.core.Animatable(if (reduced) target else 0f) }
    var showWord by remember { mutableStateOf(reduced) }
    var showMessage by remember { mutableStateOf(reduced) }
    var showActions by remember { mutableStateOf(reduced) }

    LaunchedEffect(state.updatedAtMillis) {
        if (reduced) {
            needle.snapTo(target)
            showWord = true
            showMessage = true
            showActions = true
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            return@LaunchedEffect
        }
        needle.snapTo(0f)
        val past = (target + 0.16f).coerceAtMost(0.92f).coerceAtLeast(target)
        needle.animateTo(past, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        needle.animateTo(
            target,
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        showWord = true
        delay(280)
        showMessage = true
        delay(220)
        showActions = true
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StandardToggle(selected = state.standard, onSelect = onStandard)
        SemicircleGauge(fraction = needle.value)
        val wordScale by animateFloatAsState(
            targetValue = if (showWord) 1f else 0.72f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "word-scale",
        )
        val wordAlpha by animateFloatAsState(
            targetValue = if (showWord) 1f else 0f,
            animationSpec = tween(if (reduced) 0 else 280),
            label = "word-alpha",
        )
        Text(
            text = stringResource(zoneNameRes(state.zone)),
            color = zoneColor(state.zone),
            textAlign = TextAlign.Center,
            fontSize = 48.sp,
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.graphicsLayer {
                scaleX = wordScale
                scaleY = wordScale
                alpha = wordAlpha
            },
        )
        Text(
            text = stringResource(
                R.string.percent_of_safe_limit,
                formatPlainPercent(state.combinedPercent),
                stringResource(if (state.standard == ExposureStandard.INDIA_DOT) R.string.authority_india else R.string.authority_fcc),
            ),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { alpha = wordAlpha },
        )
        AnimatedVisibility(visible = showMessage, enter = fadeIn(tween(if (reduced) 0 else 280))) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        }
        val mostlyOwnPhone = state.zone != ExposureZone.NORMAL &&
            state.ownPhone.percentOfLimit > state.outsidePercent
        AnimatedVisibility(visible = showMessage && mostlyOwnPhone, enter = fadeIn(tween(if (reduced) 0 else 280))) {
            Text(
                text = stringResource(R.string.mostly_own_phone),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(visible = showActions, enter = fadeIn(tween(if (reduced) 0 else 280))) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onDetails, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.see_details), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                OutlinedButton(
                    onClick = onAgain,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.check_again))
                }
                if (shouldOfferReport(state.outsidePercent)) {
                    ReportToFccButton(state)
                }
            }
        }
    }
}

@Composable
private fun ReportToFccButton(state: DashboardState) {
    var open by remember { mutableStateOf(false) }
    val overLimit = state.outsidePercent > 100.0
    if (overLimit) {
        Button(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = HighColor,
                contentColor = Color.White,
            ),
        ) { Text(stringResource(if (state.standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT) R.string.report_to_dot else R.string.report_to_fcc)) }
    } else {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(if (state.standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT) R.string.report_to_dot else R.string.report_to_fcc)) }
    }
    if (open) {
        FccReportSheet(state = state, onDismiss = { open = false })
    }
}

@Composable
private fun SemicircleGauge(fraction: Float) {
    val needleColor = MaterialTheme.colorScheme.onBackground
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            val stroke = 16.dp.toPx()
            val labels = listOf(0f to "0%", 1f / 3f to "10%", 2f / 3f to "50%", 1f to "100%")
            val paint = android.graphics.Paint().apply {
                color = labelColor.toArgb()
                textSize = 12.sp.toPx()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
            }
            val halfWidest = labels.maxOf { paint.measureText(it.second) } / 2f
            val edgePad = 4.dp.toPx()
            val center = Offset(size.width / 2f, size.height - paint.descent() - 6.dp.toPx())
            val aboveBaseline = -paint.ascent() + 2.dp.toPx()
            val byWidth = size.width / 2f - edgePad - halfWidest
            val byHeight = (center.y - aboveBaseline) / 0.87f
            val labelRadius = min(byWidth, byHeight).coerceAtLeast(48.dp.toPx())
            val radius = (labelRadius - 18.dp.toPx()).coerceAtLeast(40.dp.toPx())
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            listOf(NormalColor, ModerateColor, HighColor).forEachIndexed { index, color ->
                drawArc(
                    color = color,
                    startAngle = 180f + index * 60f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
            }
            val clamped = fraction.coerceIn(0f, 1f)
            val angle = Math.toRadians((180f + 180f * clamped).toDouble())
            val tip = Offset(
                center.x + (radius - stroke) * cos(angle).toFloat(),
                center.y + (radius - stroke) * sin(angle).toFloat(),
            )
            drawLine(
                color = needleColor,
                start = center,
                end = tip,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = needleColor, radius = 7.dp.toPx(), center = center)
            labels.forEach { (mark, text) ->
                val markAngle = Math.toRadians((180f + 180f * mark).toDouble())
                val x = (center.x + labelRadius * cos(markAngle).toFloat())
                    .coerceIn(halfWidest + edgePad, size.width - halfWidest - edgePad)
                val y = center.y + labelRadius * sin(markAngle).toFloat()
                drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
            }
        }
        Text(
            text = "of the FCC limit",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
        )
    }
}
