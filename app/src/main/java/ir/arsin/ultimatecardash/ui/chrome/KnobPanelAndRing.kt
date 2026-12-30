package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import ir.arsin.ultimatecardash.core.RingEngine
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pixel-Faithful Luxury CNC-Machined Rotary Dial (Waveshare Knob 1.8" / Godwit Flagship Concept):
 * - Wide anodized brushed-gunmetal outer bezel with 24 bold CNC-milled radial grooves & metallic specular rim
 * - 6 jewel-like LED indicators embedded cleanly INSIDE the center of the metallic bezel (zero overlap with inner glass!)
 * - Recessed black shadow groove separating the outer metal bezel from the deep matte OLED circular screen
 * - Inset multi-layer luminous neon progress ring sweeping clockwise from 12 o'clock with soft radial bloom
 * - Oversized ultra-crisp pure-white tabular numeral readout in the OLED center!
 */
@Composable
fun OnScreenRotaryDial(
    knob: KnobState,
    hapticEnabled: Boolean,
    onTurn: (Int) -> Unit,
    onPress: () -> Unit,
    onHold: () -> Unit,
    size: Dp = 214.dp,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val haptic = LocalHapticFeedback.current
    val indicatorColor = Color(0xFF000000L or knob.indicatorHex.toLong())
    var lastAngleDeg by remember { mutableFloatStateOf(Float.NaN) }
    var accumDeg by remember { mutableFloatStateOf(0f) }

    // Determine normalized fill fraction cleanly (supports volume %, brightness %, temp, etc.)
    val numericPct = knob.value.toFloatOrNull()
    val fillFrac = when {
        knob.unit == "%" && numericPct != null -> (numericPct / 100f).coerceIn(0.06f, 1f)
        knob.scaleSteps > 0 -> (knob.scalePos.toFloat() / knob.scaleSteps.toFloat()).coerceIn(0.08f, 1f)
        else -> 0.72f
    }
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
                            val stepDeg = 20f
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
            val outerR = this.size.minDimension / 2f - 3f
            val bezelThickness = outerR * 0.21f
            val glassR = outerR - bezelThickness

            // 1. Subtle soft colored outer ambient glow on pure OLED black
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(indicatorColor.copy(alpha = 0.14f), Color.Transparent),
                    center = c,
                    radius = outerR + 10f
                ),
                radius = outerR + 10f,
                center = c
            )

            // 2. Thick CNC-machined gunmetal anodized aluminum outer bezel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (p.dark) {
                        listOf(Color(0xFF47505E), Color(0xFF282E37), Color(0xFF191E25), Color(0xFF2D343F))
                    } else {
                        listOf(Color(0xFFF0F3F7), Color(0xFFC5CED9))
                    },
                    start = Offset(c.x - outerR * 0.7f, c.y - outerR),
                    end = Offset(c.x + outerR * 0.7f, c.y + outerR)
                ),
                radius = outerR,
                center = c
            )

            // Crisp machined chamfered outer steel lip highlight
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.55f))
                ),
                radius = outerR - 0.8f,
                center = c,
                style = Stroke(width = 2.0f)
            )

            // 3. 24 Bold CNC radial knurled perimeter grooves (pure metallic texture around bezel!)
            for (i in 0 until 24) {
                val deg = i * 15f
                val rad = deg * PI / 180.0
                val p1 = Offset(c.x + ((outerR - 1.5f) * cos(rad)).toFloat(), c.y + ((outerR - 1.5f) * sin(rad)).toFloat())
                val p2 = Offset(c.x + ((glassR + 3.5f) * cos(rad)).toFloat(), c.y + ((glassR + 3.5f) * sin(rad)).toFloat())
                // Dark engraved groove + thin metallic catch-light beside it
                drawLine(Color(0xFF0A0D11).copy(alpha = 0.72f), p1, p2, strokeWidth = 2.4f)
                val radLight = (deg + 1.4f) * PI / 180.0
                val l1 = Offset(c.x + ((outerR - 2.5f) * cos(radLight)).toFloat(), c.y + ((outerR - 2.5f) * sin(radLight)).toFloat())
                val l2 = Offset(c.x + ((glassR + 4.5f) * cos(radLight)).toFloat(), c.y + ((glassR + 4.5f) * sin(radLight)).toFloat())
                drawLine(Color.White.copy(alpha = 0.11f), l1, l2, strokeWidth = 1.0f)
            }

            // 4. 6 Jewel-like LED dots embedded cleanly in the CENTER of the upper metallic bezel (exact concept match!)
            val ledR = outerR - bezelThickness * 0.48f
            val ledAnglesDeg = floatArrayOf(-18f, 0f, 18f, 36f, 54f, 72f)
            val litLeds = (fillFrac * 6f).roundToInt().coerceIn(1, 6)
            for (k in 0 until 6) {
                val isLit = k < litLeds
                val rad = (ledAnglesDeg[k] - 90f) * PI / 180.0
                val pt = Offset(c.x + (ledR * cos(rad)).toFloat(), c.y + (ledR * sin(rad)).toFloat())
                // Recessed dark metallic socket around each LED
                drawCircle(color = Color(0xFF0B0E13), radius = if (largeDial) 5.5f else 4.2f, center = pt)
                if (isLit) {
                    drawCircle(color = indicatorColor.copy(alpha = 0.38f), radius = if (largeDial) 9.5f else 7.2f, center = pt)
                    drawCircle(color = indicatorColor, radius = if (largeDial) 3.8f else 3.0f, center = pt)
                    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = if (largeDial) 1.5f else 1.2f, center = pt)
                } else {
                    drawCircle(color = Color(0xFF39424F), radius = if (largeDial) 2.8f else 2.2f, center = pt)
                }
            }

            // 5. Recessed inner metallic shadow trough separating bezel from OLED screen
            drawCircle(color = Color(0xFF020305), radius = glassR + 2.5f, center = c)
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.White.copy(alpha = 0.14f))),
                radius = glassR + 1.5f,
                center = c,
                style = Stroke(width = 2.5f)
            )

            // 6. Deep pure-black OLED center glass with delicate top glass sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (p.dark) listOf(Color(0xFF10141A), Color(0xFF050709), Color(0xFF020304)) else listOf(Color.White, Color(0xFFEDF1F5)),
                    center = Offset(c.x, c.y - glassR * 0.32f),
                    radius = glassR * 1.3f
                ),
                radius = glassR - 1f,
                center = c
            )

            // 7. Sleek Luminous Neon Progress Ring cleanly inset INSIDE the OLED glass!
            val arcR = glassR - (if (largeDial) 16f else 12f)
            val arcTopLeft = Offset(c.x - arcR, c.y - arcR)
            val arcSize = Size(arcR * 2f, arcR * 2f)
            val coreW = if (largeDial) 8.5f else 6.0f

            // Subtle dark track ring
            drawCircle(
                color = Color(0xFF191F27),
                radius = arcR,
                center = c,
                style = Stroke(width = coreW)
            )

            val sweepDeg = if (fillFrac >= 0.99f) 360f else (355f * fillFrac)
            val startDeg = -90f // Starts sharply at 12 o'clock clockwise, matching the flagship concept!

            // Outer soft neon bloom
            drawArc(
                color = indicatorColor.copy(alpha = 0.16f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = coreW + 14f, cap = StrokeCap.Round)
            )
            // Mid glow halo
            drawArc(
                color = indicatorColor.copy(alpha = 0.38f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = coreW + 6f, cap = StrokeCap.Round)
            )
            // Crisp neon core stroke
            drawArc(
                color = indicatorColor,
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = coreW, cap = StrokeCap.Round)
            )
        }

        // Ultra-Crisp OLED Center Typography
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp)
        ) {
            Text(
                text = knob.label,
                color = p.tx2,
                fontSize = if (largeDial) 11.sp else 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                maxLines = 1
            )
            Text(
                text = "${knob.value}${knob.unit}",
                style = tabularNumberStyle(
                    sizeSp = when {
                        knob.value.length > 4 -> if (largeDial) 20f else 15f
                        largeDial -> 36f
                        else -> 24f
                    },
                    weight = FontWeight.ExtraBold,
                    color = p.tx
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = knob.sub,
                color = indicatorColor,
                fontSize = if (largeDial) 13.sp else 10.sp,
                fontWeight = FontWeight.Bold,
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
        modifier = modifier.width(356.dp),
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
                    size = 164.dp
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
