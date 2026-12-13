package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ContactEntity
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidIcons
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class IncomingCallSession(
    val phoneNumber: String,
    val contact: ContactEntity?,
    val subtitle: String = "mobile",
    val isSuspectedSpam: Boolean = false,
    val isFaceTime: Boolean = false
)

/**
 * Flagship iPhone 18 Pro Max Liquid Glass Incoming Call Screen:
 * - Expanding Dynamic Island live audio waveform capsule
 * - Full-bleed Contact Poster display typography & organic liquid-aurora portrait backdrop
 * - Quick Reply, Remind Me, and Instant Spam Block liquid glass pills
 * - Interactive Liquid Glass Slide-to-Answer bar PLUS Decline & Accept orbs
 */
@Composable
fun IncomingCallOverlay(
    session: IncomingCallSession,
    onAcceptAudio: () -> Unit,
    onAcceptFaceTime: () -> Unit,
    onDecline: () -> Unit,
    onQuickReplyDecline: (String) -> Unit,
    onBlockSpam: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showQuickReplies by remember { mutableStateOf(false) }

    BackHandler(onBack = onDecline)

    val infinite = rememberInfiniteTransition(label = "incoming_pro_max")
    val auroraPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora"
    )
    val shimmerX by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slide_shimmer"
    )
    val ringPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    val callerName = session.contact?.displayName ?: session.phoneNumber
    val initials = session.contact?.initials ?: callerName.firstOrNull()?.uppercase() ?: "!"
    val colorIndex = session.contact?.avatarColorIndex ?: if (session.isSuspectedSpam) 2 else 0

    val backdropGradient = if (session.isSuspectedSpam) {
        listOf(Color(0xFF28090F), Color(0xFF4A101B), Color(0xFF140508))
    } else {
        listOf(Color(0xFF071627), Color(0xFF0E2C49), Color(0xFF050E19))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(backdropGradient))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Full-bleed liquid glass portrait aurora behind Contact Poster
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val c1 = Offset(w * (0.28f + 0.14f * cos(auroraPhase)), h * (0.30f + 0.08f * sin(auroraPhase)))
            val c2 = Offset(w * (0.76f + 0.12f * sin(auroraPhase)), h * (0.58f + 0.08f * cos(auroraPhase)))
            val orb1 = if (session.isSuspectedSpam) Color(0xFFFF453A).copy(alpha = 0.34f) else Color(0xFF38BDF8).copy(alpha = 0.34f)
            val orb2 = if (session.isSuspectedSpam) Color(0xFFF97316).copy(alpha = 0.28f) else Color(0xFF34D399).copy(alpha = 0.28f)
            drawCircle(
                brush = Brush.radialGradient(listOf(orb1, Color.Transparent), center = c1, radius = w * 0.78f),
                radius = w * 0.78f,
                center = c1
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(orb2, Color.Transparent), center = c2, radius = w * 0.70f),
                radius = w * 0.70f,
                center = c2
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Dynamic Island Liquid Pill
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.84f))
                        .border(
                            width = 1.dp,
                            color = if (session.isSuspectedSpam) {
                                Color(0xFFFF453A).copy(alpha = 0.75f)
                            } else {
                                Color.White.copy(alpha = 0.22f)
                            },
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (session.isSuspectedSpam) Color(0xFFFF453A) else Color(0xFF30D158))
                    )
                    Text(
                        text = when {
                            session.isSuspectedSpam -> "Spam Shield Warning"
                            session.isFaceTime -> "FaceTime Video"
                            else -> "Incoming HD Call"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    // Dynamic Island animated audio waveform
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0..3) {
                            val barH = 5f + 10f * abs(sin(auroraPhase * 3f + i * 1.1f))
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(barH.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (session.isSuspectedSpam) Color(0xFFFF6961) else Color(0xFF30D158)
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Massive iPhone 18 Pro Max Contact Poster Typography
                Text(
                    text = if (session.isSuspectedSpam) "SUSPECTED SPAM" else session.subtitle.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (session.isSuspectedSpam) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.76f),
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = callerName,
                    fontFamily = PlusJakartaSans,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("incoming_caller_name")
                )
                if (session.contact != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = session.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Luminous Floating Contact Poster Avatar Orb
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ContactAvatar(
                        initials = initials,
                        colorIndex = colorIndex,
                        photoUri = session.contact?.photoUri,
                        size = 120.dp
                    )
                }
            }

            // Quick Replies / Spam Block / Controls Stack
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = showQuickReplies,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        shape = RoundedCornerShape(24.dp),
                        tintOverride = Color.White.copy(alpha = 0.14f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Can't talk right now. Call you back?",
                                "On my way!",
                                "In a meeting — text me if urgent."
                            ).forEach { reply ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .clickable { onQuickReplyDecline(reply) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = reply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Glass Utility Pills: Message | Block Spam | FaceTime Answer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 22.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IncomingQuickPill(
                        icon = LiquidIcons.Messages,
                        label = "Message",
                        onClick = { showQuickReplies = !showQuickReplies },
                        testTagName = "incoming_quick_reply_btn"
                    )
                    IncomingQuickPill(
                        icon = LiquidIcons.SpamShield,
                        label = "Block Spam",
                        tint = Color(0xFFFF6961),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBlockSpam()
                        },
                        testTagName = "incoming_block_spam_btn"
                    )
                    IncomingQuickPill(
                        icon = LiquidIcons.Video,
                        label = "FaceTime",
                        tint = Color(0xFF30D158),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAcceptFaceTime()
                        },
                        testTagName = "incoming_facetime_accept_btn"
                    )
                }

                // Interactive Liquid Glass Slide-to-Answer Capsule
                LiquidSlideToAnswerBar(
                    shimmerFraction = shimmerX,
                    onAnswered = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (session.isFaceTime) onAcceptFaceTime() else onAcceptAudio()
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Classic Dual Action Orbs (Decline Red | Accept Green)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .shadow(18.dp, CircleShape, spotColor = Color(0xFFFF3B30))
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30))
                                .border(1.4.dp, Color.White.copy(alpha = 0.48f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDecline()
                                }
                                .testTag("incoming_decline_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LiquidIcons.PhoneEnd,
                                contentDescription = "Decline call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Decline",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size((72f * ringPulse).dp)
                                .shadow(20.dp, CircleShape, spotColor = Color(0xFF30D158))
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF34E060), Color(0xFF1DB954))
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (session.isFaceTime) onAcceptFaceTime() else onAcceptAudio()
                                }
                                .testTag("incoming_accept_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (session.isFaceTime) LiquidIcons.Video else LiquidIcons.PhoneFilled,
                                contentDescription = "Accept call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Accept",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingQuickPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTagName: String,
    tint: Color = Color.White
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun LiquidSlideToAnswerBar(
    shimmerFraction: Float,
    onAnswered: () -> Unit
) {
    val density = LocalDensity.current
    val thumbSize = 58.dp
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var answered by remember { mutableStateOf(false) }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "slide_thumb"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.18f),
                        Color(0xFF30D158).copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(34.dp)
            )
            .padding(5.dp)
            .testTag("incoming_slide_to_answer")
    ) {
        val maxSlidePx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (animatedOffsetPx / maxSlidePx).coerceIn(0f, 1f)

        Text(
            text = "slide to answer",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = ((1f - progress * 1.4f) * (0.55f + 0.45f * shimmerFraction)).coerceIn(0f, 1f)),
            letterSpacing = 0.6.sp,
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(12.dp, CircleShape, spotColor = Color(0xFF30D158))
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF34E060), Color(0xFF1DB954)))
                )
                .border(1.4.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                .pointerInput(maxSlidePx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx >= maxSlidePx * 0.72f && !answered) {
                                answered = true
                                dragOffsetPx = maxSlidePx
                                onAnswered()
                            } else {
                                dragOffsetPx = 0f
                            }
                        },
                        onDragCancel = { dragOffsetPx = 0f }
                    ) { _, dragAmount ->
                        if (!answered) {
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxSlidePx)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LiquidIcons.PhoneFilled,
                contentDescription = "Slide to answer",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
