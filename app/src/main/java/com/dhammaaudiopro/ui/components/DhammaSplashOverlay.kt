package com.dhammaaudiopro.ui.components

import android.os.Handler
import android.os.Looper

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DhammaSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(visible) {
        if (!visible) return@DisposableEffect onDispose {}
        val handler = Handler(Looper.getMainLooper())
        val finishRunnable = Runnable { onFinished() }
        handler.postDelayed(finishRunnable, 1150L)
        onDispose { handler.removeCallbacks(finishRunnable) }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val logoAlpha = remember { Animatable(0f) }
        val logoScale = remember { Animatable(0.91f) }
        val textAlpha = remember { Animatable(0f) }
        val textOffsetY = remember { Animatable(14f) }
        val auraPulse = remember { Animatable(0.88f) }

        LaunchedEffect(Unit) {
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                )
            }
            launch {
                auraPulse.animateTo(
                    targetValue = 1.06f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
                auraPulse.animateTo(
                    targetValue = 0.96f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(140L)
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(140L)
                textOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
        }

        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dhamma_splash_overlay")
                .semantics { contentDescription = "DHAMMA AUDIO Splash Screen" }
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF0A1725),
                                0.45f to Color(0xFF0F2538),
                                0.80f to Color(0xFF0C1D2D),
                                1.00f to Color(0xFF08121D)
                            )
                        )
                    )
                    // Ambient serene jade aura behind lower sanctuary
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2CB5AC).copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.54f),
                            radius = w * 0.72f
                        ),
                        center = Offset(w * 0.5f, h * 0.54f),
                        radius = w * 0.72f
                    )
                    // Warm golden sanctuary glow behind logo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFF6D277).copy(alpha = 0.24f),
                                Color(0xFFE0A942).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.43f),
                            radius = w * 0.58f
                        ),
                        center = Offset(w * 0.5f, h * 0.43f),
                        radius = w * 0.58f
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onFinished
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Premium Pro 3D Golden Dhamma & Peace Emblem
                Canvas(
                    modifier = Modifier
                        .size(212.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                ) {
                    drawPremiumDhammaEmblem(auraPulse = auraPulse.value)
                }

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha.value
                        translationY = textOffsetY.value
                    }
                ) {
                    Text(
                        text = "DHAMMA AUDIO",
                        style = TextStyle(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFFFF8DF),
                                    Color(0xFFF5D47D),
                                    Color(0xFFD59D38)
                                )
                            ),
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.4.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("dhamma_splash_title")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Delicate golden ornamental hairline divider
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Canvas(modifier = Modifier.width(56.dp).height(2.dp)) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color(0xFFEBC364).copy(alpha = 0.85f))
                                )
                            )
                        }
                        Canvas(modifier = Modifier.padding(horizontal = 10.dp).size(7.dp)) {
                            val half = size.width / 2f
                            val diamond = Path().apply {
                                moveTo(half, 0f)
                                lineTo(size.width, half)
                                lineTo(half, size.height)
                                lineTo(0f, half)
                                close()
                            }
                            drawPath(diamond, color = Color(0xFFFBE39D))
                        }
                        Canvas(modifier = Modifier.width(56.dp).height(2.dp)) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0xFFEBC364).copy(alpha = 0.85f), Color.Transparent)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "မြတ်ဗုဒ္ဓတရားတော်များ",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFFEBE2CC).copy(alpha = 0.90f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPremiumDhammaEmblem(auraPulse: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val center = Offset(cx, cy)
    val outerRadius = size.minDimension * 0.36f

    // 1. Multi-layered Premium Golden Glow & Gentle Radiant Rays
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE28A).copy(alpha = 0.36f),
                Color(0xFFE5AB3D).copy(alpha = 0.14f),
                Color(0xFF2CB5AC).copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = center,
            radius = size.minDimension * 0.50f * auraPulse
        ),
        center = center,
        radius = size.minDimension * 0.50f * auraPulse
    )

    // Subtle 8-way golden halo light rays
    val rayStart = outerRadius * 0.94f
    val rayEnd = outerRadius * 1.32f * auraPulse
    for (i in 0 until 8) {
        val angleRad = (i * 45.0) * PI / 180.0
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        val startPt = Offset(cx + rayStart * cosA, cy + rayStart * sinA)
        val endPt = Offset(cx + rayEnd * cosA, cy + rayEnd * sinA)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFCE297).copy(alpha = 0.45f), Color.Transparent),
                start = startPt,
                end = endPt
            ),
            start = startPt,
            end = endPt,
            strokeWidth = if (i % 2 == 0) 2.6.dp.toPx() else 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Fine outer orbital halo ring
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0x66FCE59C),
                Color(0x18FCE59C),
                Color(0x666FE3E0),
                Color(0x18FCE59C),
                Color(0x66FCE59C)
            ),
            center = center
        ),
        radius = outerRadius * 1.15f,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
    )

    // 2. 3D Depth Drop Shadow + Beveled Metallic Gold Outer Ring
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy + 8.dp.toPx()),
            radius = outerRadius * 1.08f
        ),
        center = Offset(cx, cy + 8.dp.toPx()),
        radius = outerRadius * 1.08f
    )

    // Recessed sapphire-jade glass medallion core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF19425D),
                Color(0xFF102A3D),
                Color(0xFF0A1926)
            ),
            center = Offset(cx, cy - outerRadius * 0.25f),
            radius = outerRadius * 1.15f
        ),
        center = center,
        radius = outerRadius
    )

    // 3D Glass specular top reflection inside medallion
    drawArc(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
            startY = cy - outerRadius,
            endY = cy
        ),
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - outerRadius * 0.88f, cy - outerRadius * 0.88f),
        size = Size(outerRadius * 1.76f, outerRadius * 1.76f),
        style = Stroke(width = outerRadius * 0.16f, cap = StrokeCap.Round)
    )

    // 3D Metallic gold beveled medallion border
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF6D6),
                Color(0xFFF2C968),
                Color(0xFF9F6E1C),
                Color(0xFFE7BA55),
                Color(0xFFFFEBA8)
            ),
            start = Offset(cx - outerRadius, cy - outerRadius),
            end = Offset(cx + outerRadius, cy + outerRadius)
        ),
        center = center,
        radius = outerRadius,
        style = Stroke(width = 3.2.dp.toPx())
    )

    // Inner subtle hairline gold ring
    drawCircle(
        color = Color(0x55FBE094),
        center = center,
        radius = outerRadius * 0.89f,
        style = Stroke(width = 1.dp.toPx())
    )

    // 3. Sacred Peace Lotus Pedestal (lower portion of emblem)
    val lotusBaseY = cy + outerRadius * 0.56f
    drawLotusPetal(
        base = Offset(cx, lotusBaseY),
        tip = Offset(cx - outerRadius * 0.52f, lotusBaseY - outerRadius * 0.22f),
        width = outerRadius * 0.18f,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFF0C2), Color(0xFFD99E34)),
            start = Offset(cx - outerRadius * 0.5f, lotusBaseY - outerRadius * 0.2f),
            end = Offset(cx, lotusBaseY)
        )
    )
    drawLotusPetal(
        base = Offset(cx, lotusBaseY),
        tip = Offset(cx + outerRadius * 0.52f, lotusBaseY - outerRadius * 0.22f),
        width = outerRadius * 0.18f,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFF0C2), Color(0xFFD99E34)),
            start = Offset(cx + outerRadius * 0.5f, lotusBaseY - outerRadius * 0.2f),
            end = Offset(cx, lotusBaseY)
        )
    )
    drawLotusPetal(
        base = Offset(cx, lotusBaseY),
        tip = Offset(cx - outerRadius * 0.29f, lotusBaseY - outerRadius * 0.34f),
        width = outerRadius * 0.17f,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFF8DF), Color(0xFFE6B652)),
            start = Offset(cx - outerRadius * 0.3f, lotusBaseY - outerRadius * 0.34f),
            end = Offset(cx, lotusBaseY)
        )
    )
    drawLotusPetal(
        base = Offset(cx, lotusBaseY),
        tip = Offset(cx + outerRadius * 0.29f, lotusBaseY - outerRadius * 0.34f),
        width = outerRadius * 0.17f,
        brush = Brush.linearGradient(
            listOf(Color(0xFFFFF8DF), Color(0xFFE6B652)),
            start = Offset(cx + outerRadius * 0.3f, lotusBaseY - outerRadius * 0.34f),
            end = Offset(cx, lotusBaseY)
        )
    )

    // 4. Golden 8-Spoked Dharmachakra (Wheel of Dhamma) centered slightly above lotus
    val wheelCenter = Offset(cx, cy - outerRadius * 0.05f)
    val wheelR = outerRadius * 0.48f
    val hubR = outerRadius * 0.145f

    // Dharmachakra drop shadow for 3D elevation above recessed glass
    drawCircle(
        color = Color.Black.copy(alpha = 0.40f),
        center = Offset(wheelCenter.x, wheelCenter.y + 3.dp.toPx()),
        radius = wheelR,
        style = Stroke(width = 5.5.dp.toPx())
    )

    // 8 Spokes with 3D gradient sheen
    val goldSpokeBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFF7D8), Color(0xFFF0C45C), Color(0xFFB88022)),
        start = Offset(wheelCenter.x - wheelR, wheelCenter.y - wheelR),
        end = Offset(wheelCenter.x + wheelR, wheelCenter.y + wheelR)
    )
    for (i in 0 until 8) {
        val angle = (i * 45.0) * PI / 180.0
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        drawLine(
            brush = goldSpokeBrush,
            start = Offset(wheelCenter.x + hubR * cosA, wheelCenter.y + hubR * sinA),
            end = Offset(wheelCenter.x + wheelR * cosA, wheelCenter.y + wheelR * sinA),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Outer golden rim finials
        val finialCenter = Offset(
            wheelCenter.x + (wheelR + 4.8.dp.toPx()) * cosA,
            wheelCenter.y + (wheelR + 4.8.dp.toPx()) * sinA
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF8DF), Color(0xFFE2AD42)),
                center = finialCenter,
                radius = 3.dp.toPx()
            ),
            center = finialCenter,
            radius = 2.6.dp.toPx()
        )
    }

    // Dharmachakra main rim
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF8DF),
                Color(0xFFF2C964),
                Color(0xFFAB761E),
                Color(0xFFFFE598)
            ),
            start = Offset(wheelCenter.x - wheelR, wheelCenter.y - wheelR),
            end = Offset(wheelCenter.x + wheelR, wheelCenter.y + wheelR)
        ),
        center = wheelCenter,
        radius = wheelR,
        style = Stroke(width = 4.5.dp.toPx())
    )

    // Hub ring + luminous golden core jewel
    drawCircle(
        color = Color(0xFF0E2538),
        center = wheelCenter,
        radius = hubR
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFF6D6), Color(0xFFE9BA54)),
            start = Offset(wheelCenter.x - hubR, wheelCenter.y - hubR),
            end = Offset(wheelCenter.x + hubR, wheelCenter.y + hubR)
        ),
        center = wheelCenter,
        radius = hubR,
        style = Stroke(width = 2.8.dp.toPx())
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFFCE293), Color(0xFFD4962E)),
            center = Offset(wheelCenter.x - 1.5.dp.toPx(), wheelCenter.y - 1.5.dp.toPx()),
            radius = hubR * 0.65f
        ),
        center = wheelCenter,
        radius = hubR * 0.56f
    )

    // 5. Shimmering golden dust motes around the aura
    val motes = listOf(
        Triple(-0.92f, -0.78f, 2.2f),
        Triple(0.95f, -0.68f, 1.8f),
        Triple(-1.05f, 0.25f, 1.6f),
        Triple(1.06f, 0.34f, 2.0f),
        Triple(-0.64f, 0.92f, 1.5f),
        Triple(0.68f, 0.88f, 1.7f)
    )
    motes.forEach { (mx, my, r) ->
        drawCircle(
            color = Color(0xFFFFE7A1).copy(alpha = 0.70f),
            center = Offset(cx + outerRadius * mx, cy + outerRadius * my),
            radius = r.dp.toPx()
        )
    }
}

private fun DrawScope.drawLotusPetal(
    base: Offset,
    tip: Offset,
    width: Float,
    brush: Brush
) {
    val dx = tip.x - base.x
    val dy = tip.y - base.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val midX = (base.x + tip.x) * 0.52f
    val midY = (base.y + tip.y) * 0.52f

    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(midX + nx * width, midY + ny * width, tip.x, tip.y)
        quadraticTo(midX - nx * width, midY - ny * width, base.x, base.y)
        close()
    }
    drawPath(path = path, brush = brush)
}
