package com.dropora.app.ui.screens

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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

@Composable
fun WelcomeScreen(
    themeMode: ThemeMode,
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep status bar icons white over the deep navy/blue hero top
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
            controller?.isAppearanceLightNavigationBars = restoreLightBars
            onDispose {
                controller?.isAppearanceLightStatusBars = restoreLightBars
                controller?.isAppearanceLightNavigationBars = restoreLightBars
            }
        }
    }

    val floatTransition = rememberInfiniteTransition(label = "welcomeFloat")
    val parcelFloatY by floatTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "parcelFloat"
    )
    val badgeFloatY by floatTransition.animateFloat(
        initialValue = 5f,
        targetValue = -5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badgeFloat"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper Illustrated Blue Hero Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepNavy, RoyalBlue, CobaltBlue),
                        start = Offset.Zero,
                        end = Offset(900f, 1100f)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Brand + Skip Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Row {
                            Text(
                                text = "Drop",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "ora",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = SunsetOrange
                            )
                        }
                    }

                    TextButton(onClick = onGetStarted) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Custom Animated Route & Parcel Illustration
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Decorative background route arc & glowing rings
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Subtle translucent rings
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = h * 0.46f,
                            center = Offset(w * 0.5f, h * 0.52f)
                        )
                        drawCircle(
                            color = SunsetOrange.copy(alpha = 0.14f),
                            radius = h * 0.30f,
                            center = Offset(w * 0.5f, h * 0.52f)
                        )

                        // Curved dashed delivery path
                        val routePath = Path().apply {
                            moveTo(w * 0.10f, h * 0.72f)
                            cubicTo(
                                w * 0.30f, h * 0.25f,
                                w * 0.68f, h * 0.82f,
                                w * 0.90f, h * 0.32f
                            )
                        }
                        drawPath(
                            path = routePath,
                            color = Color(0xFF93C5FD).copy(alpha = 0.7f),
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                            )
                        )

                        // Origin dot (white + blue ring)
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(w * 0.10f, h * 0.72f)
                        )
                        drawCircle(
                            color = CobaltBlue,
                            radius = 4.dp.toPx(),
                            center = Offset(w * 0.10f, h * 0.72f)
                        )

                        // Destination dot (Sunset Orange + white center)
                        drawCircle(
                            color = SunsetOrange,
                            radius = 10.dp.toPx(),
                            center = Offset(w * 0.90f, h * 0.32f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.dp.toPx(),
                            center = Offset(w * 0.90f, h * 0.32f)
                        )
                    }

                    // Floating isometric Dropora parcel cube
                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(0, parcelFloatY.dp.roundToPx()) }
                            .size(110.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(80.dp)) {
                                val sx = size.width / 108f
                                val sy = size.height / 108f
                                fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)

                                val body = Path().apply {
                                    moveTo(pt(54f, 18f).x, pt(54f, 18f).y)
                                    lineTo(pt(86f, 36f).x, pt(86f, 36f).y)
                                    lineTo(pt(86f, 72f).x, pt(86f, 72f).y)
                                    lineTo(pt(54f, 90f).x, pt(54f, 90f).y)
                                    lineTo(pt(22f, 72f).x, pt(22f, 72f).y)
                                    lineTo(pt(22f, 36f).x, pt(22f, 36f).y)
                                    close()
                                }
                                drawPath(body, Color.White)

                                val top = Path().apply {
                                    moveTo(pt(54f, 18f).x, pt(54f, 18f).y)
                                    lineTo(pt(86f, 36f).x, pt(86f, 36f).y)
                                    lineTo(pt(54f, 54f).x, pt(54f, 54f).y)
                                    lineTo(pt(22f, 36f).x, pt(22f, 36f).y)
                                    close()
                                }
                                drawPath(top, Color(0xFFDBEAFE))

                                val right = Path().apply {
                                    moveTo(pt(54f, 54f).x, pt(54f, 54f).y)
                                    lineTo(pt(86f, 36f).x, pt(86f, 36f).y)
                                    lineTo(pt(86f, 72f).x, pt(86f, 72f).y)
                                    lineTo(pt(54f, 90f).x, pt(54f, 90f).y)
                                    close()
                                }
                                drawPath(right, Color(0xFFBFDBFE))

                                val arrow = Path().apply {
                                    moveTo(pt(54f, 44f).x, pt(54f, 44f).y)
                                    lineTo(pt(61f, 44f).x, pt(61f, 44f).y)
                                    lineTo(pt(61f, 59f).x, pt(61f, 59f).y)
                                    lineTo(pt(69f, 59f).x, pt(69f, 59f).y)
                                    lineTo(pt(54f, 75f).x, pt(54f, 75f).y)
                                    lineTo(pt(39f, 59f).x, pt(39f, 59f).y)
                                    lineTo(pt(47f, 59f).x, pt(47f, 59f).y)
                                    lineTo(pt(47f, 44f).x, pt(47f, 44f).y)
                                    close()
                                }
                                drawPath(arrow, SunsetOrange)
                            }
                        }
                    }

                    // Top-left floating Express chip
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 6.dp, top = 16.dp)
                            .offset { IntOffset(0, badgeFloatY.dp.roundToPx()) },
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = SunsetOrange,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Express · Same Day",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavy
                            )
                        }
                    }

                    // Bottom-right floating Live Delivered chip
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 14.dp)
                            .offset { IntOffset(0, (-badgeFloatY).dp.roundToPx()) },
                        shape = RoundedCornerShape(50),
                        color = SunsetOrange,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Live Tracking",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Lower White Welcome Copy, Feature Cards & Get Started CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = buildAnnotatedString {
                    append("Deliver smarter,\ntrack ")
                    withStyle(SpanStyle(color = SunsetOrange)) {
                        append("every drop")
                    }
                    append(".")
                },
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 29.sp,
                    lineHeight = 35.sp
                ),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Book parcels in seconds, drop off at 24/7 smart locker hubs, and follow every milestone live.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Feature Highlight List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WelcomeFeatureRow(
                    icon = Icons.Rounded.Bolt,
                    iconTint = SunsetOrange,
                    title = "Instant Fare & Booking",
                    subtitle = "Transparent rates & DRP- tracking IDs"
                )
                WelcomeFeatureRow(
                    icon = Icons.Rounded.MyLocation,
                    iconTint = RoyalBlue,
                    title = "Step-by-Step Timeline",
                    subtitle = "Follow pickups, transit & final handoff"
                )
                WelcomeFeatureRow(
                    icon = Icons.Rounded.Storefront,
                    iconTint = CobaltBlue,
                    title = "Smart Locker Hubs",
                    subtitle = "Nearby 24/7 pickup & drop-off stations"
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Primary Get Started Button (Sunset Orange)
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunsetOrange,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 1.dp
                ),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Text(
                    text = "Get Started",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Instant access · No sign-up required",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = iconTint.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    DroporaTheme(themeMode = ThemeMode.LIGHT) {
        WelcomeScreen(themeMode = ThemeMode.LIGHT, onGetStarted = {})
    }
}
