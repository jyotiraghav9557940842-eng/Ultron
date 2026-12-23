package com.aj.ultron.ui.orb

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aj.ultron.data.AssistantState
import com.aj.ultron.ui.theme.ErrorCrimson
import com.aj.ultron.ui.theme.UltronThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitalParticle(
    val radiusFactor: Float,
    val inclination: Float,
    val phase: Float,
    val speed: Float,
    val size: Float,
    val useSecondaryColor: Boolean
)

/**
 * Interactive 3D-style futuristic ULTRON AI Core rendered entirely with Jetpack Compose Canvas.
 * Dynamically reacts to:
 * - SYSTEM_ONLINE / STANDBY: Calm slow rotation & subtle breathing
 * - CONNECTING: Converging cyan/ultraviolet scan arcs
 * - LISTENING: Expanding cyan energy rings & real-time microphone waveform bars
 * - THINKING: Accelerated orbital particle swarm & rapid dual-ring rotation
 * - SPEAKING: Synchronized audio-reactive shockwaves & radial spectrum equalizer
 * - CONNECTION_FAILED: Controlled crimson warning pulse
 */
@Composable
fun UltronAiCore(
    state: AssistantState,
    audioLevel: Float,
    spectrumBands: List<Float>,
    modifier: Modifier = Modifier,
    size: Dp = 300.dp,
    onTap: () -> Unit = {}
) {
    val palette = UltronThemeTokens.palette

    val targetPrimary = when (state) {
        AssistantState.CONNECTION_FAILED -> ErrorCrimson
        AssistantState.THINKING -> palette.secondaryAccent
        else -> palette.primaryAccent
    }
    val targetSecondary = when (state) {
        AssistantState.CONNECTION_FAILED -> Color(0xFFFF7A59)
        AssistantState.THINKING -> palette.primaryAccent
        else -> palette.secondaryAccent
    }

    val primaryColor by animateColorAsState(targetPrimary, tween(450), label = "corePrimary")
    val secondaryColor by animateColorAsState(targetSecondary, tween(450), label = "coreSecondary")

    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f),
        label = "smoothAudio"
    )

    val speedMultiplier = when (state) {
        AssistantState.THINKING -> 2.8f
        AssistantState.SPEAKING -> 1.85f
        AssistantState.CONNECTING -> 2.2f
        AssistantState.LISTENING -> 1.4f
        AssistantState.CONNECTION_FAILED -> 0.8f
        else -> 0.55f
    }

    val infinite = rememberInfiniteTransition(label = "ultronCoreAnim")

    val masterPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "masterPhase"
    )

    val fastRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastRotation"
    )

    val breath by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val ripplePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripplePhase"
    )

    val particles = remember {
        List(28) { i ->
            val angle = (i * 2.39996f) // Golden angle distribution
            OrbitalParticle(
                radiusFactor = 0.44f + ((i % 5) * 0.068f),
                inclination = ((i % 7) - 3) * 0.24f,
                phase = angle,
                speed = 0.65f + (i % 4) * 0.35f,
                size = 2.1f + (i % 3) * 1.15f,
                useSecondaryColor = i % 3 == 0
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures { onTap() }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val baseRadius = minOf(w, h) * 0.24f
            val reactiveScale = when (state) {
                AssistantState.LISTENING -> 1f + smoothLevel * 0.22f
                AssistantState.SPEAKING -> 1f + smoothLevel * 0.28f
                else -> breath
            }
            val coreRadius = baseRadius * reactiveScale
            val spinDeg = fastRotation * speedMultiplier
            val orbitAngle = masterPhase * speedMultiplier

            // 1. Deep atmospheric halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.28f + smoothLevel * 0.22f),
                        secondaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minOf(w, h) * 0.50f
                ),
                center = center,
                radius = minOf(w, h) * 0.50f
            )

            // 2. Expanding audio/state ripple rings
            val ringCount = if (state == AssistantState.LISTENING || state == AssistantState.SPEAKING) 3 else 2
            for (r in 0 until ringCount) {
                val p = (ripplePhase + r.toFloat() / ringCount) % 1f
                val maxExpand = if (state == AssistantState.SPEAKING) 0.49f else 0.46f
                val radius = coreRadius * 1.05f + (minOf(w, h) * maxExpand - coreRadius) * p
                val alpha = ((1f - p) * (0.28f + smoothLevel * 0.38f)).coerceIn(0f, 0.72f)
                drawCircle(
                    color = (if (r % 2 == 0) primaryColor else secondaryColor).copy(alpha = alpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (r == 0) 2.2f else 1.3f)
                )
            }

            // 3. Outer holographic telemetry tick ring
            val tickRadius = minOf(w, h) * 0.445f
            val totalTicks = 48
            for (i in 0 until totalTicks) {
                val angleRad = ((i * (360f / totalTicks)) + (spinDeg * 0.12f)) * (PI / 180.0)
                val isMajor = i % 4 == 0
                val inner = tickRadius - (if (isMajor) 10f else 5f)
                val outer = tickRadius + (if (isMajor) 4f else 0f)
                val sx = center.x + cos(angleRad).toFloat() * inner
                val sy = center.y + sin(angleRad).toFloat() * inner
                val ex = center.x + cos(angleRad).toFloat() * outer
                val ey = center.y + sin(angleRad).toFloat() * outer
                drawLine(
                    color = primaryColor.copy(alpha = if (isMajor) 0.52f else 0.20f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isMajor) 2.1f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // 4. Radial real-time audio spectrum equalizer bars
            val barCount = 32
            val barInnerRadius = minOf(w, h) * 0.325f
            val maxBarLen = minOf(w, h) * 0.105f
            for (i in 0 until barCount) {
                val rawBand = spectrumBands.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                val idleWave = when (state) {
                    AssistantState.THINKING -> 0.18f + 0.16f * sin(orbitAngle * 3f + i * 0.55f).toFloat()
                    AssistantState.CONNECTING -> 0.12f + 0.14f * sin(orbitAngle * 2f + i * 0.45f).toFloat()
                    AssistantState.CONNECTION_FAILED -> 0.10f + 0.08f * sin(orbitAngle * 4f + i).toFloat()
                    else -> 0.06f + 0.04f * sin(orbitAngle + i * 0.4f).toFloat()
                }
                val amplitude = when (state) {
                    AssistantState.LISTENING, AssistantState.SPEAKING -> maxOf(rawBand, 0.08f + smoothLevel * 0.25f)
                    else -> idleWave.coerceAtLeast(0.04f)
                }
                val barLen = maxBarLen * amplitude
                val angleRad = ((i * (360f / barCount)) - 90f) * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                val start = Offset(center.x + cosA * barInnerRadius, center.y + sinA * barInnerRadius)
                val end = Offset(center.x + cosA * (barInnerRadius + barLen), center.y + sinA * (barInnerRadius + barLen))
                val barColor = if (i % 2 == 0) primaryColor else secondaryColor
                drawLine(
                    color = barColor.copy(alpha = (0.35f + amplitude * 0.65f).coerceIn(0f, 1f)),
                    start = start,
                    end = end,
                    strokeWidth = if (amplitude > 0.35f) 4.2f else 3f,
                    cap = StrokeCap.Round
                )
            }

            // 5. Dual counter-rotating segmented energy arcs
            val outerArcR = minOf(w, h) * 0.39f
            val outerTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
            val outerSize = Size(outerArcR * 2f, outerArcR * 2f)
            for (seg in 0 until 3) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.72f),
                    startAngle = spinDeg + seg * 120f,
                    sweepAngle = 68f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }

            val innerArcR = minOf(w, h) * 0.295f
            val innerTopLeft = Offset(center.x - innerArcR, center.y - innerArcR)
            val innerSize = Size(innerArcR * 2f, innerArcR * 2f)
            for (seg in 0 until 4) {
                drawArc(
                    color = secondaryColor.copy(alpha = 0.78f),
                    startAngle = (-spinDeg * 1.45f) + seg * 90f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
            }

            // 6. Back-hemisphere orbital particles
            val projected = particles.map { p ->
                val theta = p.phase + orbitAngle * p.speed
                val rx = minOf(w, h) * p.radiusFactor
                val x = cos(theta) * rx
                val z = sin(theta) * cos(p.inclination)
                val y = sin(theta) * sin(p.inclination) * rx * 0.85f
                Triple(Offset(center.x + x, center.y + y), z, p)
            }

            projected.filter { it.second < 0f }.forEach { (pos, z, p) ->
                val depthAlpha = (0.25f + (z + 1f) * 0.3f).coerceIn(0.15f, 0.55f)
                drawCircle(
                    color = (if (p.useSecondaryColor) secondaryColor else primaryColor).copy(alpha = depthAlpha),
                    radius = p.size * 0.8f,
                    center = pos
                )
            }

            // 7. Central 3D-style translucent energy sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.iceAccent.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.82f),
                        secondaryColor.copy(alpha = 0.48f),
                        palette.surface.copy(alpha = 0.90f)
                    ),
                    center = Offset(center.x - coreRadius * 0.22f, center.y - coreRadius * 0.24f),
                    radius = coreRadius * 1.35f
                ),
                radius = coreRadius,
                center = center
            )

            // 8. 3D rotating wireframe latitude / longitude meridians
            val meridians = 6
            for (m in 0 until meridians) {
                val phi = orbitAngle * 0.9f + (m * PI.toFloat() / meridians)
                val rx = kotlin.math.abs(cos(phi)) * coreRadius * 0.96f
                if (rx > 2f) {
                    drawOval(
                        color = palette.iceAccent.copy(alpha = 0.28f),
                        topLeft = Offset(center.x - rx, center.y - coreRadius * 0.96f),
                        size = Size(rx * 2f, coreRadius * 1.92f),
                        style = Stroke(width = 1.1f)
                    )
                }
            }
            for (lat in listOf(-0.48f, 0f, 0.48f)) {
                val yOffset = lat * coreRadius
                val ry = (coreRadius * 0.19f) * (1f - kotlin.math.abs(lat) * 0.35f)
                val halfW = kotlin.math.sqrt((1f - lat * lat).coerceAtLeast(0f)) * coreRadius * 0.96f
                drawOval(
                    color = primaryColor.copy(alpha = 0.32f),
                    topLeft = Offset(center.x - halfW, center.y + yOffset - ry),
                    size = Size(halfW * 2f, ry * 2f),
                    style = Stroke(width = 1.1f)
                )
            }

            // Inner glowing nucleus
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        palette.iceAccent.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreRadius * (0.48f + smoothLevel * 0.15f)
                ),
                radius = coreRadius * (0.48f + smoothLevel * 0.15f),
                center = center
            )

            // Crisp outer glass sphere rim
            drawCircle(
                color = palette.iceAccent.copy(alpha = 0.52f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 1.6f)
            )

            // 9. Front-hemisphere bright orbital particles with subtle glow
            projected.filter { it.second >= 0f }.forEach { (pos, z, p) ->
                val depthScale = 0.9f + z * 0.55f
                val color = if (p.useSecondaryColor) secondaryColor else primaryColor
                drawCircle(
                    color = color.copy(alpha = 0.25f),
                    radius = p.size * depthScale * 2.2f,
                    center = pos
                )
                drawCircle(
                    color = palette.iceAccent.copy(alpha = 0.85f),
                    radius = p.size * depthScale * 0.72f,
                    center = pos
                )
            }
        }
    }
}
