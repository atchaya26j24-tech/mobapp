package com.dropora.app.ui.screens

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.dropora.app.data.ThemeMode
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.DroporaTheme
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.SunsetOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    themeMode: ThemeMode,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep system bar icons crisp white on the navy/blue splash background
    val view = LocalView.current
    val restoreLightBars = when (themeMode) {
        ThemeMode.SYSTEM -> !isSystemInDarkTheme()
        ThemeMode.LIGHT -> true
        ThemeMode.DARK -> false
    }
    if (!view.isInEditMode) {
        DisposableEffect(view, restoreLightBars) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
            onDispose {
                controller?.isAppearanceLightStatusBars = restoreLightBars
                controller?.isAppearanceLightNavigationBars = restoreLightBars
            }
        }
    }

    // Sequenced animation states
    val boxScale = remember { Animatable(0.45f) }
    val boxAlpha = remember { Animatable(0f) }
    val arrowDropOffset = remember { Animatable(-48f) }
    val arrowAlpha = remember { Animatable(0f) }
    val impactRingScale = remember { Animatable(0.55f) }
    val impactRingAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(24f) }
    val taglineAlpha = remember { Animatable(0f) }
    val loaderProgress = remember { Animatable(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val ambientRingScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientRing"
    )
    val ambientGlowAlpha by pulseTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientGlow"
    )

    LaunchedEffect(Unit) {
        // 1. Parcel cube springs into view
        launch { boxAlpha.animateTo(1f, tween(320)) }
        launch {
            boxScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // 2. Sunset orange drop arrow falls into place with bounce
        delay(220)
        launch { arrowAlpha.animateTo(1f, tween(220)) }
        launch {
            arrowDropOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // 3. Impact pulse ring radiates out right as the arrow lands
        delay(240)
        launch {
            impactRingAlpha.snapTo(0.75f)
            impactRingScale.snapTo(0.65f)
            launch { impactRingScale.animateTo(1.75f, tween(650, easing = FastOutSlowInEasing)) }
            launch { impactRingAlpha.animateTo(0f, tween(650, easing = LinearEasing)) }
        }

        // 4. Reveal two-tone brand wordmark & tagline
        launch { wordmarkAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch { wordmarkOffsetY.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
        delay(180)
        launch { taglineAlpha.animateTo(1f, tween(380)) }

        // 5. Smooth bottom loader bar completion before handing off to Home
        loaderProgress.animateTo(1f, tween(durationMillis = 1150, easing = FastOutSlowInEasing))
        delay(180)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(DeepNavy, RoyalBlue, CobaltBlue),
                    start = Offset.Zero,
                    end = Offset(1080f, 2200f)
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Decorative orange diagonal glow arc at bottom
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top-right cobalt highlight orb
            drawCircle(
                color = Color(0xFF60A5FA).copy(alpha = 0.14f),
                radius = w * 0.55f,
                center = Offset(w * 0.92f, h * 0.12f)
            )

            // Signature Sunset Orange bottom wave accent
            val wavePath = Path().apply {
                moveTo(0f, h * 0.87f)
                cubicTo(
                    w * 0.30f, h * 0.80f,
                    w * 0.68f, h * 0.95f,
                    w, h * 0.84f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        SunsetOrange.copy(alpha = 0.22f),
                        SunsetOrange.copy(alpha = 0.42f)
                    )
                )
            )
        }

        // Center animated logo + brand identity
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(188.dp)
            ) {
                // Ambient pulsing radar rings
                Canvas(
                    modifier = Modifier
                        .size(188.dp)
                        .scale(ambientRingScale)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = Color.White.copy(alpha = ambientGlowAlpha * 0.45f),
                        radius = size.minDimension * 0.46f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = SunsetOrange.copy(alpha = ambientGlowAlpha * 0.65f),
                        radius = size.minDimension * 0.35f,
                        center = center
                    )
                }

                // One-shot impact ring when arrow lands
                if (impactRingAlpha.value > 0f) {
                    Canvas(
                        modifier = Modifier
                            .size(140.dp)
                            .scale(impactRingScale.value)
                            .alpha(impactRingAlpha.value)
                    ) {
                        drawCircle(
                            color = SunsetOrange,
                            radius = size.minDimension / 2f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                // White rounded emblem badge holding the animated Dropora parcel logo
                Surface(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(boxScale.value)
                        .alpha(boxAlpha.value),
                    shape = RoundedCornerShape(30.dp),
                    color = RoyalBlue.copy(alpha = 0.92f),
                    shadowElevation = 18.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        DroporaAnimatedLogoCanvas(
                            arrowOffsetY = arrowDropOffset.value,
                            arrowAlpha = arrowAlpha.value,
                            modifier = Modifier.size(88.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Two-tone Dropora wordmark
            Row(
                modifier = Modifier
                    .offset { IntOffset(0, wordmarkOffsetY.value.dp.roundToPx()) }
                    .alpha(wordmarkAlpha.value),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Drop",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp,
                    color = Color.White
                )
                Text(
                    text = "ora",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp,
                    color = SunsetOrange
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Tagline pill
            Surface(
                modifier = Modifier.alpha(taglineAlpha.value),
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "FAST · SMART · TRACKED",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.6.sp,
                    color = Color(0xFFDBEAFE),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom loading indicator
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 38.dp)
                .alpha(taglineAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LinearProgressIndicator(
                progress = { loaderProgress.value },
                modifier = Modifier
                    .width(160.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = SunsetOrange,
                trackColor = Color.White.copy(alpha = 0.24f),
                strokeCap = StrokeCap.Round
            )
            Text(
                text = "Preparing your drops...",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun DroporaAnimatedLogoCanvas(
    arrowOffsetY: Float,
    arrowAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 108f
        val sy = size.height / 108f

        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

        // Crisp white parcel cube (left facet + silhouette)
        val leftFacet = Path().apply {
            moveTo(p(54f, 20f).x, p(54f, 20f).y)
            lineTo(p(84f, 36f).x, p(84f, 36f).y)
            lineTo(p(84f, 71f).x, p(84f, 71f).y)
            lineTo(p(54f, 88f).x, p(54f, 88f).y)
            lineTo(p(24f, 71f).x, p(24f, 71f).y)
            lineTo(p(24f, 36f).x, p(24f, 36f).y)
            close()
        }
        drawPath(path = leftFacet, color = Color.White)

        // Sky-blue top facet
        val topFacet = Path().apply {
            moveTo(p(54f, 20f).x, p(54f, 20f).y)
            lineTo(p(84f, 36f).x, p(84f, 36f).y)
            lineTo(p(54f, 52f).x, p(54f, 52f).y)
            lineTo(p(24f, 36f).x, p(24f, 36f).y)
            close()
        }
        drawPath(path = topFacet, color = Color(0xFFDBEAFE))

        // Cool blue shaded right facet
        val rightFacet = Path().apply {
            moveTo(p(54f, 52f).x, p(54f, 52f).y)
            lineTo(p(84f, 36f).x, p(84f, 36f).y)
            lineTo(p(84f, 71f).x, p(84f, 71f).y)
            lineTo(p(54f, 88f).x, p(54f, 88f).y)
            close()
        }
        drawPath(path = rightFacet, color = Color(0xFFBFDBFE))

        // Animated Sunset Orange drop arrow
        if (arrowAlpha > 0f) {
            translate(top = arrowOffsetY * sy) {
                val arrow = Path().apply {
                    moveTo(p(54f, 44f).x, p(54f, 44f).y)
                    lineTo(p(61f, 44f).x, p(61f, 44f).y)
                    lineTo(p(61f, 59f).x, p(61f, 59f).y)
                    lineTo(p(69f, 59f).x, p(69f, 59f).y)
                    lineTo(p(54f, 75f).x, p(54f, 75f).y)
                    lineTo(p(39f, 59f).x, p(39f, 59f).y)
                    lineTo(p(47f, 59f).x, p(47f, 59f).y)
                    lineTo(p(47f, 44f).x, p(47f, 44f).y)
                    close()
                }
                drawPath(path = arrow, color = SunsetOrange, alpha = arrowAlpha)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashScreenPreview() {
    DroporaTheme(themeMode = ThemeMode.LIGHT) {
        SplashScreen(themeMode = ThemeMode.LIGHT, onFinished = {})
    }
}
