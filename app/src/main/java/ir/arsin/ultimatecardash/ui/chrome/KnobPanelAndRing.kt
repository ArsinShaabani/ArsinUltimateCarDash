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
 * Tactile On-Screen Haptic Rotary Dial inspired by Waveshare Knob 1.8" & Godwit Dial 1.28".
 *
 * - Spin your finger around the outer glowing bezel to turn (triggers crisp haptic ticks every 24 deg!)
 * - Tap the center glass to Press
 * - Long-press the center glass to Hold
 * Works standalone on any touchscreen — and stays 100% synced if physical USB dials are plugged in.
 */
@Composable
fun OnScreenRotaryDial(
    knob: KnobState,
    hapticEnabled: Boolean,
    onTurn: (Int) -> Unit,
    onPress: () -> Unit,
    onHold: () -> Unit,
    size: Dp = 148.dp,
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
            val outerR = this.size.minDimension / 2f - 4f

            // Soft ambient outer halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(indicatorColor.copy(alpha = 0.24f), Color.Transparent),
                    center = c,
                    radius = outerR + 6f
                ),
                radius = outerR + 6f,
                center = c
            )

            // Machined matte-obsidian rotary bezel
            drawCircle(
                brush = Brush.linearGradient(
                    colors = if (p.dark) listOf(Color(0xFF282D35), Color(0xFF0E1014)) else listOf(Color(0xFFE3E7EC), Color(0xFFCBD2D9)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = outerR - 4f,
                center = c
            )

            // 24 precision knurled perimeter ticks
            for (i in 0 until 24) {
                val rad = (i * 15f) * PI / 180.0
                val p1 = Offset(c.x + ((outerR - 6f) * cos(rad)).toFloat(), c.y + ((outerR - 6f) * sin(rad)).toFloat())
                val p2 = Offset(c.x + ((outerR - 11f) * cos(rad)).toFloat(), c.y + ((outerR - 11f) * sin(rad)).toFloat())
                drawLine(p.line.copy(alpha = 0.65f), p1, p2, strokeWidth = 1.6f)
            }

            // Inner OLED glass well
            drawCircle(color = p.screen, radius = outerR - 15f, center = c)
            drawCircle(color = p.line.copy(alpha = 0.8f), radius = outerR - 15f, center = c, style = Stroke(width = 2f))

            // Glowing progress sweep arc
            val arcInset = 18f
            val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
            drawArc(
                color = p.track,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 5.5f, cap = StrokeCap.Round)
            )
            val fillFrac = when {
                knob.scaleSteps > 0 -> (knob.scalePos.toFloat() / knob.scaleSteps.toFloat()).coerceIn(0.08f, 1f)
                else -> 0.65f
            }
            drawArc(
                color = indicatorColor,
                startAngle = 135f,
                sweepAngle = 270f * fillFrac,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )

            // 5 Godwit RGB LEDs at -144, -72, 0, 72, 144 deg
            val ledR = outerR - 8f
            for (k in 0 until 5) {
                val rgb = knob.leds.getOrNull(k) ?: RingEngine.Rgb(0, 0, 0)
                val ledCol = Color(rgb.r, rgb.g, rgb.b)
                val rad = (RingEngine.POS[k] - 90f) * PI / 180.0
                val pt = Offset(c.x + (ledR * cos(rad)).toFloat(), c.y + (ledR * sin(rad)).toFloat())
                if (rgb.r + rgb.g + rgb.b > 14) {
                    drawCircle(color = ledCol.copy(alpha = 0.32f), radius = 11f, center = pt)
                    drawCircle(color = ledCol, radius = 4.6f, center = pt)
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
                letterSpacing = 0.8.sp,
                maxLines = 1
            )
            Text(
                text = "${knob.value}${knob.unit}",
                style = tabularNumberStyle(
                    sizeSp = if (knob.value.length > 4) 16f else 24f,
                    weight = FontWeight.ExtraBold,
                    color = p.named(knob.colorName)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = knob.sub,
                color = p.tx2,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile popup panel triggered when tapping Left/Right Knob hints in the BottomBar.
 * Embeds the live draggable `OnScreenRotaryDial` plus +/- step buttons and Press/Hold pills.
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
        modifier = modifier.width(340.dp),
        radius = 24.dp,
        backgroundColor = p.card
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
                        .size(52.dp)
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
                    size = 140.dp
                )

                Box(
                    modifier = Modifier
                        .size(52.dp)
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
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
                if (holdLabel.isNotBlank()) {
                    DashActionButton(
                        label = holdLabel,
                        onClick = onHold,
                        accent = false,
                        height = 44.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
