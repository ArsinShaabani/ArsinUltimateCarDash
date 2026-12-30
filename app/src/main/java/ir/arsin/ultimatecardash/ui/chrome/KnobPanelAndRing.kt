package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.KnobState
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Number of precision LED jewel gems encircling the full 360° metallic bezel. */
const val ROTARY_BEZEL_GEM_COUNT = 24

/**
 * Pure, unit-tested circular LED gem activation curve.
 * Maps normalized progress [0f..1f] clockwise around all [gemCount] bezel jewels
 * starting at 12 o'clock (-90°):
 * - 0.00f -> all 24 gems off (0f)
 * - 0.55f -> 13 gems fully lit (1f), 14th gem smoothly faded (0.20f), remaining 10 gems off
 * - 1.00f -> all 24 gems fully lit (1f) around the entire 360° bezel
 */
fun computeBezelGemIntensities(
    progress: Float,
    gemCount: Int = ROTARY_BEZEL_GEM_COUNT
): List<Float> {
    val clamped = progress.coerceIn(0f, 1f)
    val litExact = clamped * gemCount
    return List(gemCount) { idx ->
        (litExact - idx).coerceIn(0f, 1f)
    }
}

/**
 * Precision Luxury CNC-Machined Rotary Dial (Waveshare Knob 1.8" / Godwit Flagship Concept):
 * - 100% radius-proportional Canvas geometry (identical crisp jewel proportions across 160/240/320 dpi head units)
 * - Satin anodized dark-titanium brushed outer bezel with 24 fine CNC micro-flutes & chamfered metallic specular lip
 * - Full 360° circular ring of 24 recessed crystal LED jewel gems acting as a live rotary progress bar:
 *   turning the dial up/down smoothly illuminates or extinguishes gems clockwise around the entire circumference!
 * - Recessed sapphire-black OLED center screen with a synchronized slim luminous neon ring & crisp tabular readout
 */
@Composable
fun OnScreenRotaryDial(
    knob: KnobState,
    hapticEnabled: Boolean,
    onTurn: (Int) -> Unit,
    onPress: () -> Unit,
    onHold: () -> Unit,
    size: Dp = 224.dp,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val haptic = LocalHapticFeedback.current
    val indicatorColor = Color(0xFF000000L or knob.indicatorHex.toLong())
    var lastAngleDeg by remember { mutableFloatStateOf(Float.NaN) }
    var accumDeg by remember { mutableFloatStateOf(0f) }

    val targetProgress = knob.progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "rotaryDialProgress"
    )
    val largeDial = size >= 180.dp

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(knob.side, hapticEnabled) {
                detectTapGestures(
                    onTap = {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPress()
                    },
                    onLongPress = {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHold()
                    }
                )
            }
            .pointerInput(knob.side, hapticEnabled) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        lastAngleDeg = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                        accumDeg = 0f
                    },
                    onDragEnd = { lastAngleDeg = Float.NaN; accumDeg = 0f },
                    onDragCancel = { lastAngleDeg = Float.NaN; accumDeg = 0f },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = this.size.width / 2f
                        val cy = this.size.height / 2f
                        val cur = Math.toDegrees(atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())).toFloat()
                        if (!lastAngleDeg.isNaN()) {
                            var diff = cur - lastAngleDeg
                            if (diff > 180f) diff -= 360f
                            if (diff < -180f) diff += 360f
                            accumDeg += diff
                            // 15° detent matches 24 bezel gems around 360° (1 detent = 1 gem step!)
                            val stepDeg = 15f
                            while (accumDeg >= stepDeg) {
                                accumDeg -= stepDeg
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTurn(+1)
                            }
                            while (accumDeg <= -stepDeg) {
                                accumDeg += stepDeg
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTurn(-1)
                            }
                        }
                        lastAngleDeg = cur
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f * 0.96f
            val bezelW = outerR * 0.225f
            val glassR = outerR - bezelW
            val ledR = outerR - bezelW * 0.50f

            // 1. Subtle atmospheric aura on pure OLED black (scales gently with level)
            val auraAlpha = 0.03f + 0.11f * animatedProgress
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(indicatorColor.copy(alpha = auraAlpha), Color.Transparent),
                    center = c,
                    radius = outerR * 1.12f
                ),
                radius = outerR * 1.12f,
                center = c
            )

            // 2. Machined Satin Anodized Titanium / Gunmetal Outer Bezel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (p.dark) {
                        listOf(
                            Color(0xFF3E4653),
                            Color(0xFF2B323D),
                            Color(0xFF1C2129),
                            Color(0xFF282F39)
                        )
                    } else {
                        listOf(Color(0xFFF0F3F7), Color(0xFFC5CED9))
                    },
                    start = Offset(c.x - outerR * 0.65f, c.y - outerR),
                    end = Offset(c.x + outerR * 0.65f, c.y + outerR)
                ),
                radius = outerR,
                center = c
            )

            // Subtle conical brushed-metal anisotropic sheen across the bezel ring
            if (p.dark) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Black.copy(alpha = 0.07f),
                            Color.White.copy(alpha = 0.05f)
                        ),
                        center = c
                    ),
                    radius = outerR,
                    center = c
                )
            }

            // Crisp thin chamfered outer steel edge highlight
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.62f)
                    )
                ),
                radius = outerR - outerR * 0.008f,
                center = c,
                style = Stroke(width = (outerR * 0.015f).coerceAtLeast(1.2f))
            )

            // 3. 24 Subtle CNC-Milled Radial Micro-Flutes offset by +7.5° so every jewel gem sits centered in its facet!
            val fluteStroke = (outerR * 0.012f).coerceAtLeast(1.0f)
            val fluteLightStroke = (outerR * 0.006f).coerceAtLeast(0.6f)
            val fluteDarkColor = if (p.dark) Color(0xFF090C11).copy(alpha = 0.44f) else Color(0xFF8E99A8).copy(alpha = 0.42f)
            val fluteLightColor = if (p.dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.55f)
            for (i in 0 until ROTARY_BEZEL_GEM_COUNT) {
                val deg = -90f + i * (360f / ROTARY_BEZEL_GEM_COUNT) + (180f / ROTARY_BEZEL_GEM_COUNT)
                val rad = deg * PI / 180.0
                val rOut = outerR - outerR * 0.022f
                val rIn = glassR + outerR * 0.028f
                val p1 = Offset(c.x + (rOut * cos(rad)).toFloat(), c.y + (rOut * sin(rad)).toFloat())
                val p2 = Offset(c.x + (rIn * cos(rad)).toFloat(), c.y + (rIn * sin(rad)).toFloat())
                drawLine(fluteDarkColor, p1, p2, strokeWidth = fluteStroke)

                val radLight = (deg + 1.1f) * PI / 180.0
                val l1 = Offset(c.x + ((rOut - 1f) * cos(radLight)).toFloat(), c.y + ((rOut - 1f) * sin(radLight)).toFloat())
                val l2 = Offset(c.x + ((rIn + 1f) * cos(radLight)).toFloat(), c.y + ((rIn + 1f) * sin(radLight)).toFloat())
                drawLine(fluteLightColor, l1, l2, strokeWidth = fluteLightStroke)
            }

            // Subtle ambient colored light spill cast onto the metal bezel along the illuminated jewel arc
            if (animatedProgress > 0.01f) {
                val ledArcTopLeft = Offset(c.x - ledR, c.y - ledR)
                val ledArcSize = Size(ledR * 2f, ledR * 2f)
                val spillAlpha = if (p.dark) 0.12f else 0.10f
                if (animatedProgress >= 0.995f) {
                    drawCircle(
                        color = indicatorColor.copy(alpha = spillAlpha),
                        radius = ledR,
                        center = c,
                        style = Stroke(width = bezelW * 0.60f)
                    )
                } else {
                    drawArc(
                        color = indicatorColor.copy(alpha = spillAlpha),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = ledArcTopLeft,
                        size = ledArcSize,
                        style = Stroke(width = bezelW * 0.60f, cap = StrokeCap.Round)
                    )
                }
            }

            // 4. FULL 360° RING OF 24 PRECISION JEWEL LED GEMS (Live Rotary Level Bar!)
            // Lights up clockwise from 12 o'clock (-90°) proportional to animatedProgress [0%..100%]
            val gemIntensities = computeBezelGemIntensities(animatedProgress, ROTARY_BEZEL_GEM_COUNT)
            val seatR = outerR * 0.036f
            val gemR = outerR * 0.029f
            val brightCoreColor = lerp(indicatorColor, Color.White, 0.42f)

            for (k in 0 until ROTARY_BEZEL_GEM_COUNT) {
                val intensity = gemIntensities[k]
                val deg = -90f + k * (360f / ROTARY_BEZEL_GEM_COUNT)
                val rad = deg * PI / 180.0
                val pt = Offset(
                    c.x + (ledR * cos(rad)).toFloat(),
                    c.y + (ledR * sin(rad)).toFloat()
                )

                // Subtle micro-recessed bezel socket (refined shadow, never a harsh black hole)
                drawCircle(
                    color = if (p.dark) Color(0xFF0C1016).copy(alpha = 0.55f) else Color(0xFF9AA5B4).copy(alpha = 0.45f),
                    radius = seatR,
                    center = pt
                )
                // Smoked unlit crystal jewel (cleanly indicates the full 360° ring of 24 LED positions!)
                drawCircle(
                    color = if (p.dark) Color(0xFF2B3441) else Color(0xFFCBD4E0),
                    radius = gemR,
                    center = pt
                )

                // Illuminated volumetric glowing crystal jewel state (no hollow donut artifact!)
                if (intensity > 0.02f) {
                    val bloomR = outerR * (0.072f + 0.026f * intensity)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                indicatorColor.copy(alpha = 0.68f * intensity),
                                indicatorColor.copy(alpha = 0.22f * intensity),
                                Color.Transparent
                            ),
                            center = pt,
                            radius = bloomR
                        ),
                        radius = bloomR,
                        center = pt
                    )
                    // Volumetric luminous gemstone orb (bright jewel center blending seamlessly to vibrant neon rim)
                    val litR = gemR * (1.02f + 0.14f * intensity)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                brightCoreColor.copy(alpha = 0.45f + 0.55f * intensity),
                                indicatorColor.copy(alpha = 0.35f + 0.65f * intensity),
                                indicatorColor.copy(alpha = 0.15f * intensity)
                            ),
                            center = Offset(pt.x - litR * 0.16f, pt.y - litR * 0.16f),
                            radius = litR * 1.15f
                        ),
                        radius = litR,
                        center = pt
                    )
                }
            }

            // 5. Deep Recessed Inner Bezel Well separating metal ring from OLED sapphire screen
            drawCircle(
                color = if (p.dark) Color(0xFF030406) else Color(0xFFB5BFC9),
                radius = glassR + outerR * 0.018f,
                center = c
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    if (p.dark) {
                        listOf(Color.Black.copy(alpha = 0.88f), Color.White.copy(alpha = 0.16f))
                    } else {
                        listOf(Color.Black.copy(alpha = 0.22f), Color.White.copy(alpha = 0.70f))
                    }
                ),
                radius = glassR + outerR * 0.008f,
                center = c,
                style = Stroke(width = (outerR * 0.018f).coerceAtLeast(1.4f))
            )

            // 6. Pure-Black Recessed OLED Glass Center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (p.dark) {
                        listOf(Color(0xFF0E1218), Color(0xFF050709), Color(0xFF010203))
                    } else {
                        listOf(Color.White, Color(0xFFEDF1F5))
                    },
                    center = Offset(c.x, c.y - glassR * 0.30f),
                    radius = glassR * 1.28f
                ),
                radius = glassR - outerR * 0.006f,
                center = c
            )

            // 7. Sleek Synchronized Inner OLED Luminous Progress Ring (sweeps 0°..360° in exact lockstep with bezel gems!)
            val arcR = glassR * 0.835f
            val arcTopLeft = Offset(c.x - arcR, c.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)
            val coreW = (outerR * 0.056f).coerceAtLeast(4.2f)

            // Recessed unlit OLED circular track
            drawCircle(
                color = if (p.dark) Color(0xFF171D26) else Color(0xFFDCE3EC),
                radius = arcR,
                center = c,
                style = Stroke(width = coreW * 0.90f)
            )

            if (animatedProgress > 0.005f) {
                val sweepDeg = 360f * animatedProgress
                val startDeg = -90f // 12 o'clock clockwise

                if (animatedProgress >= 0.995f) {
                    // Seamless full 360° closed ring at 100%
                    drawCircle(
                        color = indicatorColor.copy(alpha = 0.14f),
                        radius = arcR,
                        center = c,
                        style = Stroke(width = coreW * 2.4f)
                    )
                    drawCircle(
                        color = indicatorColor.copy(alpha = 0.30f),
                        radius = arcR,
                        center = c,
                        style = Stroke(width = coreW * 1.50f)
                    )
                    drawCircle(
                        color = indicatorColor,
                        radius = arcR,
                        center = c,
                        style = Stroke(width = coreW)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = arcR,
                        center = c,
                        style = Stroke(width = coreW * 0.28f)
                    )
                } else {
                    // Outer soft neon bloom
                    drawArc(
                        color = indicatorColor.copy(alpha = 0.14f),
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = coreW * 2.4f, cap = StrokeCap.Round)
                    )
                    // Mid neon glow halo
                    drawArc(
                        color = indicatorColor.copy(alpha = 0.30f),
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = coreW * 1.50f, cap = StrokeCap.Round)
                    )
                    // Razor-crisp neon lightguide core
                    drawArc(
                        color = indicatorColor,
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = coreW, cap = StrokeCap.Round)
                    )
                    // Subtle inner filament sheen
                    drawArc(
                        color = Color.White.copy(alpha = 0.26f),
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = coreW * 0.28f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Ultra-Crisp OLED Center Typography
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 30.dp)
        ) {
            Text(
                text = knob.label,
                color = Color(0xFF939EAE),
                fontSize = if (largeDial) 11.sp else 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = "${knob.value}${knob.unit}",
                style = tabularNumberStyle(
                    sizeSp = when {
                        knob.value.length > 4 -> if (largeDial) 20f else 15f
                        largeDial -> 35f
                        else -> 24f
                    },
                    weight = FontWeight.Bold,
                    color = p.tx
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = knob.sub,
                color = indicatorColor,
                fontSize = if (largeDial) 13.sp else 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile popup panel triggered when tapping Left/Right Knob hints in the BottomBar.
 */
@Composable
fun KnobPanelPopup(
    knob: KnobState,
    physicalConnected: Boolean,
    hapticEnabled: Boolean = true,
    onTurn: (Int) -> Unit,
    onPress: () -> Unit,
    onHold: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val parts = knob.hint.split(" / ")
    val pressLabel = parts.firstOrNull()?.removePrefix("Press · ")?.ifBlank { "Select" } ?: "Select"
    val holdLabel = parts.getOrNull(1)?.removePrefix("Hold · ").orEmpty()

    DashCard(
        modifier = modifier.width(362.dp),
        radius = 24.dp,
        topAccentBar = Color(0xFF000000L or knob.indicatorHex.toLong())
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = (if (knob.side == 0) "LEFT KNOB" else "RIGHT KNOB") +
                        if (physicalConnected) " · USB DIAL" else " · TOUCH HAPTIC",
                    color = if (physicalConnected) p.acc else p.tx2,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(p.track)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.tx, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.track)
                        .clickable { onTurn(-1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Turn Left", tint = p.tx, modifier = Modifier.size(28.dp))
                }

                OnScreenRotaryDial(
                    knob = knob,
                    hapticEnabled = hapticEnabled,
                    onTurn = onTurn,
                    onPress = onPress,
                    onHold = onHold,
                    size = 172.dp
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(p.track)
                        .clickable { onTurn(+1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Turn Right", tint = p.tx, modifier = Modifier.size(28.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashActionButton(
                    label = pressLabel,
                    onClick = onPress,
                    accent = true,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                )
                if (holdLabel.isNotBlank()) {
                    DashActionButton(
                        label = holdLabel,
                        onClick = onHold,
                        accent = false,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
