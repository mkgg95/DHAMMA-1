package com.dhammaaudiopro.ui.components

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.LightAmbientGoldGlow
import com.dhammaaudiopro.ui.theme.LightAmbientJadeGlow
import com.dhammaaudiopro.ui.theme.LightBackdropBottom
import com.dhammaaudiopro.ui.theme.LightBackdropMid
import com.dhammaaudiopro.ui.theme.LightBackdropTop
import com.dhammaaudiopro.ui.theme.SlateSecondary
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
        handler.postDelayed(finishRunnable, 1100L)
        onDispose { handler.removeCallbacks(finishRunnable) }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        val logoAlpha = remember { Animatable(0f) }
        val logoScale = remember { Animatable(0.92f) }
        val textAlpha = remember { Animatable(0f) }
        val textOffsetY = remember { Animatable(10f) }

        LaunchedEffect(Unit) {
            launch {
                logoAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(120L)
                textAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(120L)
                textOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }

        val interactionSource = remember { MutableInteractionSource() }
        val iconShape = RoundedCornerShape(32.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dhamma_splash_overlay")
                .semantics { contentDescription = "DHAMMA AUDIO Splash Screen" }
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    // Natural light-mode sky & ivory backdrop matching the app UI
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFFEAF6FF),
                                0.35f to LightBackdropTop,
                                0.72f to LightBackdropMid,
                                1.00f to LightBackdropBottom
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF58BDFE).copy(alpha = 0.22f),
                                LightAmbientJadeGlow.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.44f),
                            radius = w * 0.62f
                        ),
                        center = Offset(w * 0.5f, h * 0.44f),
                        radius = w * 0.62f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LightAmbientGoldGlow.copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.32f),
                            radius = w * 0.48f
                        ),
                        center = Offset(w * 0.5f, h * 0.32f),
                        radius = w * 0.48f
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
                // App Icon shown naturally at the center with subtle soft shadow & rim
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        }
                        .shadow(
                            elevation = 16.dp,
                            shape = iconShape,
                            clip = false,
                            ambientColor = DeepTealPrimary.copy(alpha = 0.30f),
                            spotColor = Color(0xFF2889D8).copy(alpha = 0.34f)
                        )
                        .clip(iconShape)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color(0xFF8CD6FA).copy(alpha = 0.72f)
                                )
                            ),
                            shape = iconShape
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.dhamma_launcher_logo),
                        contentDescription = "DHAMMA AUDIO",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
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
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.6.sp
                        ),
                        color = InkCharcoal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("dhamma_splash_title")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "မြတ်ဗုဒ္ဓတရားတော်များ",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = SlateSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
