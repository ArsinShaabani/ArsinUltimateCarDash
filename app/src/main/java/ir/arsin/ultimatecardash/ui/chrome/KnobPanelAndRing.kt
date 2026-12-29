package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.KnobState
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.RingEngine
import ir.arsin.ultimatecardash.core.tabularNumberStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile on-screen Godwit Rotary Encoder Panel with round OLED dial face + 5-LED RGB ring preview.
 * Every button routes through the exact same `actKnob(side, action, delta)` pipeline as physical USB dials.
 */
@Composable
fun KnobPanelPopup(
    knob: KnobState,
    physicalConnected: Boolean,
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
                    text = ((if (knob.side == 0) "LEFT KNOB" else "RIGHT KNOB") + if (physicalConnected) " · USB" else ""),
                    color = if (physicalConnected) p.acc else p.tx2,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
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

            // Round Dial Face + -/+ Turn Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(p.track)
                        .clickable { onTurn(-1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Turn Left", tint = p.tx, modifier = Modifier.size(30.dp))
                }

                // Live 1.28" round Godwit dial face + 5-LED RGB ring preview
                Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 6f
                        drawCircle(color = p.screen, radius = r - 4f, center = center)
                        drawCircle(color = p.line, radius = r, center = center, style = Stroke(width = 6f))
                        // 5 Godwit RGB LEDs at -144, -72, 0, 72, 144 deg
                        for (k in 0 until 5) {
                            val rgb = knob.leds.getOrNull(k) ?: RingEngine.Rgb(0, 0, 0)
                            val ledCol = Color(rgb.r, rgb.g, rgb.b)
                            val deg = RingEngine.POS[k] - 90f
                            val rad = deg * PI / 180.0
                            val pt = Offset(
                                center.x + (r * cos(rad)).toFloat(),
                                center.y + (r * sin(rad)).toFloat()
                            )
                            if (rgb.r + rgb.g + rgb.b > 12) {
                                drawCircle(color = ledCol.copy(alpha = 0.35f), radius = 14f, center = pt)
                                drawCircle(color = ledCol, radius = 6.5f, center = pt)
                            }
                        }
                        val arcColor = Color(0xFF000000L or knob.indicatorHex.toLong())
                        drawArc(
                            color = arcColor.copy(alpha = 0.45f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = knob.label, color = p.tx2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${knob.value}${knob.unit}",
                            style = tabularNumberStyle(if (knob.value.length > 4) 17f else 24f, FontWeight.ExtraBold, p.named(knob.colorName)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(text = knob.sub, color = p.tx2, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(p.track)
                        .clickable { onTurn(+1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Turn Right", tint = p.tx, modifier = Modifier.size(30.dp))
                }
            }

            // Press & Hold actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashActionButton(
                    label = pressLabel,
                    onClick = onPress,
                    accent = true,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                if (holdLabel.isNotBlank()) {
                    DashActionButton(
                        label = holdLabel,
                        onClick = onHold,
                        accent = false,
                        height = 46.dp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
