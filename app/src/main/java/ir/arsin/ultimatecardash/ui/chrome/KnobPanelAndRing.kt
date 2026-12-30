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
import kotlin.math.sin

/**
 * Luxury Machined-Titanium On-Screen Haptic Rotary Dial inspired by Waveshare Knob 1.8"
 * and matching the flagship OLED cockpit preview:
 * - 36 knurled machined bezel notches with specular metallic gradient
 * - 3-layer luminous neon bloom progress arc
 * - Glowing 5-LED halo beads embedded in the upper metal bezel
 * - Deep matte-black recessed OLED center well
 */
@Composable
fun OnScreenRotaryDial(
    knob: KnobState,
    hapticEnabled: Boolean,
    onTurn: (Int) -> Unit,
    onPress: () -> Unit,
    onHold: () -> Unit,
    size: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val haptic = LocalHapticFeedback.current
    val indicatorColor = Color(0xFF000000L or knob.indicatorHex.toLong())
    var lastAngleDeg by remember { mutableFloatStateOf(Float.NaN) }
    var accumDeg by remember { mutableFloatStateOf(0f) }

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
                            val stepDeg = 22f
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

            // 1. Subtle ambient radial neon halo around bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(indicatorColor.copy(alpha = 0.22f), Color.Transparent),
                    center = c,
                    radius = outerR + 6f
                ),
                radius = outerR + 6f,
                center = c
            )

            // 2. Machined metallic anodized aluminum outer ring
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (p.dark) {
                        listOf(Color(0xFF39414D), Color(0xFF1A1E26), Color(0xFF0C0F14), Color(0xFF232933))
                    } else {
                        listOf(Color(0xFFECEFF4), Color(0xFFC8D0DA))
                    },
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = outerR - 2f,
                center = c
            )
            // Outer machined rim hairline
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.Black.copy(alpha = 0.4f))),
                radius = outerR - 2f,
                center = c,
                style = Stroke(width = 1.6f)
            )

            // 3. 36 Precision knurled perimeter grooves
            for (i in 0 until 36) {
                val rad = (i * 10f) * PI / 180.0
                val p1 = Offset(c.x + ((outerR - 3.5f) * cos(rad)).toFloat(), c.y + ((outerR - 3.5f) * sin(rad)).toFloat())
                val p2 = Offset(c.x + ((outerR - 11f) * cos(rad)).toFloat(), c.y + ((outerR - 11f) * sin(rad)).toFloat())
                drawLine(Color.Black.copy(alpha = 0.55f), p1, p2, strokeWidth = 1.6f)
            }

            // 4. Recessed deep-OLED center glass well
            val glassR = outerR - 17f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (p.dark) listOf(Color(0xFF0F1319), Color(0xFF040507)) else listOf(Color.White, Color(0xFFEFF3F7)),
                    center = Offset(c.x, c.y - glassR * 0.25f),
                    radius = glassR * 1.25f
                ),
                radius = glassR,
                center = c
            )
            drawCircle(color = Color.White.copy(alpha = 0.10f), radius = glassR, center = c, style = Stroke(width = 1.5f))

            // 5. 3-Layer Neon Bloom Progress Arc inside glass rim
            val arcInset = 22f
            val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
            drawArc(
                color = p.track.copy(alpha = 0.7f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            val fillFrac = when {
                knob.scaleSteps > 0 -> (knob.scalePos.toFloat() / knob.scaleSteps.toFloat()).coerceIn(0.08f, 1f)
                else -> 0.72f
            }
            val sweepDeg = 270f * fillFrac
            // Outer bloom layer
            drawArc(
                color = indicatorColor.copy(alpha = 0.18f),
                startAngle = 135f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 14f, cap = StrokeCap.Round)
            )
            // Mid glow layer
            drawArc(
                color = indicatorColor.copy(alpha = 0.45f),
                startAngle = 135f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 8.5f, cap = StrokeCap.Round)
            )
            // Crisp neon core
            drawArc(
                color = indicatorColor,
                startAngle = 135f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // 6. 5 Godwit RGB LEDs embedded along the upper bezel arc (exact Waveshare/Godwit look!)
            val ledR = outerR - 9.5f
            val ledAnglesDeg = floatArrayOf(-56f, -28f, 0f, 28f, 56f)
            for (k in 0 until 5) {
                val rgb = knob.leds.getOrNull(k) ?: RingEngine.Rgb(0, 0, 0)
                val lit = (rgb.r + rgb.g + rgb.b) > 14
                val ledCol = if (lit) Color(rgb.r, rgb.g, rgb.b) else Color(0xFF282E38)
                val rad = (ledAnglesDeg[k] - 90f) * PI / 180.0
                val pt = Offset(c.x + (ledR * cos(rad)).toFloat(), c.y + (ledR * sin(rad)).toFloat())
                if (lit) {
                    drawCircle(color = ledCol.copy(alpha = 0.35f), radius = 10f, center = pt)
                    drawCircle(color = ledCol, radius = 4.2f, center = pt)
                    drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 1.6f, center = pt)
                } else {
                    drawCircle(color = ledCol, radius = 3.2f, center = pt)
                }
            }
        }

        // Crisp OLED Center Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = knob.label,
                color = p.tx2,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                maxLines = 1
            )
            Text(
                text = "${knob.value}${knob.unit}",
                style = tabularNumberStyle(
                    sizeSp = if (knob.value.length > 4) 17f else 28f,
                    weight = FontWeight.ExtraBold,
                    color = p.tx
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = knob.sub,
                color = indicatorColor,
                fontSize = 11.sp,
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
        modifier = modifier.width(346.dp),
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
                        .size(50.dp)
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
                    size = 148.dp
                )

                Box(
                    modifier = Modifier
                        .size(50.dp)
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
