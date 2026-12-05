package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.DigitStyle
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.digitFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WaliTopHeader(
    title: String,
    subtitle: String? = null,
    onOpenSettings: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = hud.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            trailingContent?.invoke()
            if (onOpenSettings != null) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ChronoHudDial(
    mainDigits: String,
    centiseconds: String,
    statusLabel: String,
    progressFraction: Float,
    isRunning: Boolean,
    digitStyle: DigitStyle,
    reducedMotion: Boolean,
    dimmedAod: Boolean = false,
    secondaryCaption: String? = null,
    statusColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    val baseGlowAlpha = if (dimmedAod) 0.14f else 0.36f
    val targetStatusColor = statusColor ?: if (isRunning) hud.ringStart else hud.mutedText
    val animatedStatusColor by animateColorAsState(
        targetValue = targetStatusColor,
        animationSpec = tween(durationMillis = 280),
        label = "status_color"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = if (isRunning) tween(durationMillis = 60, easing = LinearEasing)
        else spring(stiffness = Spring.StiffnessMediumLow),
        label = "sweep_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "hud_orbital")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val counterOrbitAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_orbit_angle"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val activeOrbit = if (isRunning && !reducedMotion) orbitAngle else 0f
    val activeCounterOrbit = if (isRunning && !reducedMotion) counterOrbitAngle else 0f
    val activePulse = if (isRunning && !reducedMotion) glowPulse else 0.78f

    BoxWithConstraints(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        val dialDiameter = maxWidth
        val mainFontSize = (dialDiameter.value * 0.148f).coerceIn(22f, 44f).sp
        val centiFontSize = (dialDiameter.value * 0.088f).coerceIn(14f, 26f).sp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val minSide = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = minSide * 0.445f
            val innerRadius = minSide * 0.382f
            val scannerRadius = minSide * 0.352f
            val ringStroke = (minSide * 0.032f).coerceAtLeast(6f)

            // Pulsing ambient radial halo
            if (!hud.isLight) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            hud.glowPrimary.copy(alpha = (if (isRunning) baseGlowAlpha else baseGlowAlpha * 0.5f) * activePulse),
                            hud.glowSecondary.copy(alpha = (if (isRunning) baseGlowAlpha * 0.5f else 0.08f) * activePulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = minSide * 0.53f
                    ),
                    radius = minSide * 0.53f,
                    center = center
                )
            }

            // Inner glassmorphic dark dial
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        hud.cardSurface.copy(alpha = if (dimmedAod) 0.65f else 0.94f),
                        hud.canvasBottom.copy(alpha = 0.98f)
                    ),
                    center = center,
                    radius = innerRadius
                ),
                radius = innerRadius,
                center = center
            )

            // Counter-rotating dashed holographic scanner ring
            rotate(degrees = activeCounterOrbit, pivot = center) {
                drawCircle(
                    color = hud.ringEnd.copy(alpha = if (isRunning) 0.42f else 0.16f),
                    radius = scannerRadius,
                    center = center,
                    style = Stroke(
                        width = 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 18f), 0f)
                    )
                )
            }

            // 60-tick precision telemetry bezel
            val tickOuter = outerRadius * 0.965f
            for (i in 0 until 60) {
                val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                val isMajor = i % 5 == 0
                val tickInner = if (isMajor) outerRadius * 0.885f else outerRadius * 0.925f
                val start = Offset(
                    x = center.x + (cos(angleRad) * tickInner).toFloat(),
                    y = center.y + (sin(angleRad) * tickInner).toFloat()
                )
                val end = Offset(
                    x = center.x + (cos(angleRad) * tickOuter).toFloat(),
                    y = center.y + (sin(angleRad) * tickOuter).toFloat()
                )
                drawLine(
                    color = if (isMajor) {
                        hud.ringStart.copy(alpha = if (isRunning) 0.72f * activePulse else 0.45f)
                    } else {
                        hud.mutedText.copy(alpha = 0.25f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5f else 1.3f,
                    cap = StrokeCap.Round
                )
            }

            // Base track ring
            drawArc(
                color = hud.ringTrack.copy(alpha = 0.68f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = ringStroke)
            )

            // Rotating sci-fi orbital comet arc & satellite node when running
            if (isRunning && !reducedMotion) {
                rotate(degrees = activeOrbit, pivot = center) {
                    val orbitalR = outerRadius * 1.055f
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                hud.ringEnd.copy(alpha = 0.85f),
                                hud.ringStart,
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(center.x - orbitalR, center.y - orbitalR),
                        size = Size(orbitalR * 2f, orbitalR * 2f),
                        style = Stroke(width = ringStroke * 0.36f, cap = StrokeCap.Round)
                    )
                    // Satellite node at leading edge (140 deg)
                    val satRad = Math.toRadians(140.0)
                    val satPos = Offset(
                        x = center.x + (cos(satRad) * orbitalR).toFloat(),
                        y = center.y + (sin(satRad) * orbitalR).toFloat()
                    )
                    drawCircle(
                        color = hud.ringStart,
                        radius = ringStroke * 0.36f,
                        center = satPos
                    )
                }
            }

            // Active progress sweep arc
            val sweep = animatedProgress * 360f
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            hud.ringStart,
                            hud.ringEnd,
                            hud.ringStart
                        ),
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )

                val tipAngleRad = Math.toRadians((sweep - 90f).toDouble())
                val tipCenter = Offset(
                    x = center.x + (cos(tipAngleRad) * outerRadius).toFloat(),
                    y = center.y + (sin(tipAngleRad) * outerRadius).toFloat()
                )
                drawCircle(
                    color = hud.ringStart.copy(alpha = 0.45f * activePulse),
                    radius = ringStroke * 0.95f,
                    center = tipCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = ringStroke * 0.5f,
                    center = tipCenter
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (!secondaryCaption.isNullOrBlank()) {
                Text(
                    text = secondaryCaption.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = hud.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = mainDigits,
                    style = TextStyle(
                        fontFamily = digitFontFamily(digitStyle),
                        fontWeight = FontWeight.Bold,
                        fontSize = mainFontSize,
                        fontFeatureSettings = "tnum",
                        letterSpacing = 0.8.sp
                    ),
                    color = if (dimmedAod) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                if (centiseconds.isNotEmpty()) {
                    Text(
                        text = centiseconds,
                        style = TextStyle(
                            fontFamily = digitFontFamily(digitStyle),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = centiFontSize,
                            fontFeatureSettings = "tnum"
                        ),
                        color = hud.ringStart.copy(alpha = if (dimmedAod) 0.65f else 0.95f),
                        modifier = Modifier.padding(bottom = 3.dp, start = 1.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = animatedStatusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, animatedStatusColor.copy(alpha = 0.58f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    if (isRunning && !reducedMotion) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .scale(0.8f + (activePulse * 0.35f))
                                .clip(CircleShape)
                                .background(animatedStatusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    AnimatedContent(
                        targetState = statusLabel,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.92f)) togetherWith
                                (fadeOut(tween(140)) + scaleOut(targetScale = 0.92f))
                        },
                        label = "status_pill_text"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = animatedStatusColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonActionButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    isHero: Boolean = false,
    isActivePulse: Boolean = false,
    reducedMotion: Boolean = false,
    size: Dp = if (isHero) 82.dp else 62.dp,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btn_scale"
    )
    val animatedAccent by animateColorAsState(
        targetValue = if (enabled) accentColor else hud.mutedText.copy(alpha = 0.35f),
        animationSpec = tween(220),
        label = "btn_accent"
    )

    val auraTransition = rememberInfiniteTransition(label = "btn_aura")
    val auraScale by auraTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isHero && isActivePulse && enabled && !reducedMotion) {
                Box(
                    modifier = Modifier
                        .size(size)
                        .scale(auraScale)
                        .clip(CircleShape)
                        .border(
                            width = 1.5.dp,
                            color = animatedAccent.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(scale)
                    .size(size)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                animatedAccent.copy(alpha = if (isHero) 0.30f else 0.16f),
                                hud.cardSurface.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .border(
                        width = if (isHero) 2.5.dp else 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                animatedAccent,
                                animatedAccent.copy(alpha = 0.55f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick
                    )
                    .semantics { contentDescription = label }
                    .testTag(testTag)
            ) {
                AnimatedContent(
                    targetState = icon,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f)) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.72f))
                    },
                    label = "btn_icon_morph"
                ) { targetIcon ->
                    Icon(
                        imageVector = targetIcon,
                        contentDescription = null,
                        tint = if (enabled) {
                            if (isHero) animatedAccent else MaterialTheme.colorScheme.onSurface
                        } else {
                            hud.mutedText.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(if (isHero) 34.dp else 24.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else hud.mutedText.copy(alpha = 0.45f),
            maxLines = 1
        )
    }
}

@Composable
fun HudSectionCard(
    modifier: Modifier = Modifier,
    accentBorder: Color? = null,
    content: @Composable () -> Unit
) {
    val hud = LocalWaliHudColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = hud.cardSurface.copy(alpha = if (hud.isLight) 0.96f else 0.84f),
        border = BorderStroke(1.dp, accentBorder ?: hud.cardBorder)
    ) {
        content()
    }
}
