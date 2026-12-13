package com.ikshana.vikiran.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikshana.vikiran.R
import com.ikshana.vikiran.domain.ExposureZone
import com.ikshana.vikiran.ui.components.motionReduced
import com.ikshana.vikiran.ui.components.zoneColor
import kotlinx.coroutines.launch
import kotlin.math.min

private val BannerInk = Color(0xFF041311)
private val BannerDeep = Color(0xFF0C3330)
private val BannerGlow = Color(0xFF1C6B62)
private val BannerText = Color(0xFFF4FBF9)

@Composable
fun WelcomeScreens(
    standard: com.ikshana.vikiran.domain.ExposureStandard,
    onFinished: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val reduced = motionReduced()
    val page = pagerState.currentPage

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { index ->
            if (index == 0) {
                BannerPage()
            } else {
                ExplainPage(standard)
            }
        }
        if (page == 0) {
            TextButton(
                onClick = onFinished,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp),
            ) {
                Text(stringResource(R.string.skip), color = BannerText)
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { index ->
                    val selected = index == page
                    Box(
                        Modifier
                            .size(if (selected) 10.dp else 8.dp)
                            .background(
                                color = if (page == 0) {
                                    if (selected) BannerText else BannerText.copy(alpha = 0.35f)
                                } else if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
            Button(
                onClick = {
                    if (page == 0) {
                        scope.launch {
                            if (reduced) pagerState.scrollToPage(1) else pagerState.animateScrollToPage(1)
                        }
                    } else {
                        onFinished()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = if (page == 0) {
                    ButtonDefaults.buttonColors(
                        containerColor = BannerText,
                        contentColor = BannerInk,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(
                    text = stringResource(if (page == 0) R.string.next else R.string.get_started),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BannerPage() {
    val reduced = motionReduced()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BannerInk, BannerDeep, Color(0xFF14584F)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 148.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(260.dp)
                    .clipToBounds(),
            ) {
                WelcomeRings(reduced)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.app_name),
                color = BannerText,
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.welcome_subtitle),
                color = BannerText.copy(alpha = 0.88f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp),
            )
            Spacer(Modifier.height(16.dp))
            WelcomeTagline(reduced)
        }
    }
}

@Composable
private fun WelcomeTagline(reduced: Boolean) {
    var visible by remember { mutableStateOf(reduced) }
    LaunchedEffect(reduced) {
        if (reduced) {
            visible = true
        } else {
            kotlinx.coroutines.delay(420)
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 480),
        label = "tagline",
    )
    Text(
        text = stringResource(R.string.welcome_tagline),
        color = Color(0xFFD5F3EF).copy(alpha = 0.78f),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 28.dp)
            .graphicsLayer { this.alpha = alpha },
    )
}

@Composable
private fun WelcomeRings(reduced: Boolean) {
    if (reduced) {
        RingCanvas(pulse = 0.55f, animate = false)
    } else {
        AnimatedRings()
    }
}

@Composable
private fun AnimatedRings() {
    val transition = rememberInfiniteTransition(label = "welcome-rings")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "welcome-pulse",
    )
    RingCanvas(pulse = pulse, animate = true)
}

@Composable
private fun RingCanvas(pulse: Float, animate: Boolean) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = min(size.width, size.height) / 2f * 0.86f
            for (ring in 1..3) {
                drawCircle(
                    color = BannerGlow.copy(alpha = 0.35f),
                    radius = maxR * ring / 3.5f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            if (animate) {
                repeat(3) { index ->
                    val t = (pulse + index / 3f) % 1f
                    drawCircle(
                        color = Color(0xFF8EE0D4).copy(alpha = (1f - t) * 0.55f),
                        radius = maxR * t,
                        center = center,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = BannerText,
            modifier = Modifier.size(54.dp),
        )
    }
}

@Composable
private fun ExplainPage(standard: com.ikshana.vikiran.domain.ExposureStandard) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 28.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.what_is_this),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(
                if (standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT) {
                    R.string.what_is_this_body_india
                } else {
                    R.string.what_is_this_body
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SourceIcon(Icons.Rounded.Wifi, stringResource(R.string.wifi))
            SourceIcon(Icons.Rounded.Bluetooth, stringResource(R.string.bluetooth))
            SourceIcon(Icons.Rounded.CellTower, stringResource(R.string.towers_short))
            SourceIcon(Icons.Rounded.Smartphone, stringResource(R.string.your_phone))
        }
        ZoneLine(ExposureZone.NORMAL, R.string.zone_normal_line)
        ZoneLine(ExposureZone.MODERATE, R.string.zone_moderate_line)
        ZoneLine(ExposureZone.HIGH, R.string.zone_high_line)
        Text(
            text = stringResource(
                if (standard == com.ikshana.vikiran.domain.ExposureStandard.INDIA_DOT) {
                    R.string.honesty_india
                } else {
                    R.string.honesty
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourceIcon(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ZoneLine(zone: ExposureZone, text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyLarge,
        color = zoneColor(zone),
    )
}
