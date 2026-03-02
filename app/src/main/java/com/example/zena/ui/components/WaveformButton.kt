package com.example.zena.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.zena.R
import com.example.zena.data.model.ConversationState
import com.example.zena.ui.theme.ZenaActionGreen
import com.example.zena.ui.theme.ZenaBackground
import com.example.zena.ui.theme.ZenaDanger
import com.example.zena.ui.theme.ZenaIntentPurple
import com.example.zena.ui.theme.ZenaMuted
import com.example.zena.ui.theme.ZenaVoiceBlue

@Composable
fun WaveformButton(
    conversationState: ConversationState,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")

    // Pulsing scale for LISTENING state
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Ring expansion for LISTENING state
    val ringExpand by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring"
    )

    // Rotation for PROCESSING state
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Glow pulse for CONFIRMING state
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    // Flash for ERROR state
    val errorFlash by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "errorFlash"
    )

    val buttonSize = 160.dp

    // Determine colors based on state
    val (primaryColor, iconTint) = when (conversationState) {
        ConversationState.IDLE -> ZenaMuted.copy(alpha = 0.5f) to Color.White
        ConversationState.LISTENING -> ZenaVoiceBlue to Color.White
        ConversationState.PROCESSING -> ZenaIntentPurple to Color.White
        ConversationState.CONFIRMING -> ZenaActionGreen to ZenaBackground
        ConversationState.EXECUTING -> ZenaActionGreen to ZenaBackground
        ConversationState.SPEAKING -> ZenaVoiceBlue.copy(alpha = 0.7f) to Color.White
        ConversationState.AWAITING_INFO -> ZenaVoiceBlue to Color.White
        ConversationState.ERROR -> ZenaDanger to Color.White
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.size(buttonSize)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f

            when (conversationState) {
                ConversationState.LISTENING, ConversationState.AWAITING_INFO -> {
                    // Expanding rings
                    for (i in 0..2) {
                        val ringOffset = (ringExpand + i * 0.33f) % 1f
                        val ringRadius = baseRadius * (1f + ringOffset * 0.6f)
                        val ringAlpha = (1f - ringOffset) * 0.4f
                        drawCircle(
                            color = ZenaVoiceBlue.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    // Pulsing main circle
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ZenaVoiceBlue.copy(alpha = 0.4f),
                                ZenaVoiceBlue.copy(alpha = 0.1f)
                            ),
                            center = center,
                            radius = baseRadius * pulseScale
                        ),
                        radius = baseRadius * pulseScale,
                        center = center
                    )
                    drawCircle(
                        color = ZenaVoiceBlue,
                        radius = baseRadius * 0.65f,
                        center = center
                    )
                }

                ConversationState.PROCESSING -> {
                    // Rotating arc
                    drawCircle(
                        color = ZenaIntentPurple.copy(alpha = 0.15f),
                        radius = baseRadius,
                        center = center
                    )
                    rotate(rotation, pivot = center) {
                        drawArc(
                            color = ZenaIntentPurple,
                            startAngle = 0f,
                            sweepAngle = 120f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx()),
                            topLeft = Offset(
                                center.x - baseRadius * 0.85f,
                                center.y - baseRadius * 0.85f
                            ),
                            size = androidx.compose.ui.geometry.Size(
                                baseRadius * 1.7f,
                                baseRadius * 1.7f
                            )
                        )
                    }
                    drawCircle(
                        color = ZenaIntentPurple.copy(alpha = 0.8f),
                        radius = baseRadius * 0.6f,
                        center = center
                    )
                }

                ConversationState.CONFIRMING -> {
                    // Green glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ZenaActionGreen.copy(alpha = glowAlpha * 0.5f),
                                ZenaActionGreen.copy(alpha = 0f)
                            ),
                            center = center,
                            radius = baseRadius * 1.3f
                        ),
                        radius = baseRadius * 1.3f,
                        center = center
                    )
                    drawCircle(
                        color = ZenaActionGreen,
                        radius = baseRadius * 0.65f,
                        center = center
                    )
                }

                ConversationState.EXECUTING -> {
                    // Flash effect
                    drawCircle(
                        color = ZenaActionGreen.copy(alpha = glowAlpha),
                        radius = baseRadius * 0.75f,
                        center = center
                    )
                    drawCircle(
                        color = ZenaActionGreen,
                        radius = baseRadius * 0.6f,
                        center = center
                    )
                }

                ConversationState.ERROR -> {
                    // Red flash
                    drawCircle(
                        color = ZenaDanger.copy(alpha = errorFlash * 0.3f),
                        radius = baseRadius,
                        center = center
                    )
                    drawCircle(
                        color = ZenaDanger.copy(alpha = errorFlash),
                        radius = baseRadius * 0.65f,
                        center = center
                    )
                }

                else -> {
                    // IDLE, SPEAKING, AWAITING_INFO — static circle
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.1f),
                        radius = baseRadius,
                        center = center
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = baseRadius * 0.65f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.2f),
                        radius = baseRadius * 0.6f,
                        center = center
                    )
                }
            }
        }

        // Icon in the center
        Icon(
            painter = painterResource(
                id = when (conversationState) {
                    ConversationState.CONFIRMING -> android.R.drawable.ic_input_add
                    ConversationState.ERROR -> android.R.drawable.ic_delete
                    else -> android.R.drawable.ic_btn_speak_now
                }
            ),
            contentDescription = when (conversationState) {
                ConversationState.IDLE -> "Hold to speak"
                ConversationState.LISTENING -> "Listening"
                ConversationState.PROCESSING -> "Processing"
                ConversationState.CONFIRMING -> "Confirm"
                ConversationState.EXECUTING -> "Executing"
                ConversationState.SPEAKING -> "Speaking"
                ConversationState.ERROR -> "Error"
                ConversationState.AWAITING_INFO -> "Awaiting info"
            },
            tint = iconTint,
            modifier = Modifier.size(48.dp)
        )
    }
}
