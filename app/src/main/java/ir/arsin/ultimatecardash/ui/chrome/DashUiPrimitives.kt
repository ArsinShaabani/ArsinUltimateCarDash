package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.VehicleBodyState

fun appIconFor(app: DashAppId): ImageVector = when (app) {
    DashAppId.HOME -> Icons.Rounded.Dashboard
    DashAppId.NAV -> Icons.Rounded.Navigation
    DashAppId.TRAILS -> Icons.Rounded.Route
    DashAppId.MEDIA -> Icons.Rounded.MusicNote
    DashAppId.RADIO -> Icons.Rounded.Radio
    DashAppId.AIRCRAFT -> Icons.Rounded.AirplanemodeActive
    DashAppId.SHIPS -> Icons.Rounded.DirectionsBoat
    DashAppId.WEATHER -> Icons.Rounded.WbSunny
    DashAppId.CLIMATE -> Icons.Rounded.AcUnit
    DashAppId.PHONE -> Icons.Rounded.Call
    DashAppId.TPMS -> Icons.Rounded.TireRepair
    DashAppId.TRIP -> Icons.Rounded.LocalGasStation
    DashAppId.ENERGY -> Icons.Rounded.BatteryChargingFull
    DashAppId.DIAG -> Icons.Rounded.Build
    DashAppId.CARPLAY -> Icons.Rounded.CastConnected
    DashAppId.SPORT -> Icons.Rounded.Speed
    DashAppId.DSP -> Icons.Rounded.GraphicEq
    DashAppId.HUD -> Icons.Rounded.Flip
    DashAppId.WATER -> Icons.Rounded.WaterDrop
    DashAppId.LEVEL -> Icons.Rounded.Explore
    DashAppId.TRACK -> Icons.Rounded.Flag
    DashAppId.LIGHTS -> Icons.Rounded.Lightbulb
    DashAppId.AMBIENT -> Icons.Rounded.Palette
    DashAppId.CAMS -> Icons.Rounded.Videocam
    DashAppId.PICTURES -> Icons.Rounded.PhotoLibrary
    DashAppId.VIDEOS -> Icons.Rounded.Movie
    DashAppId.ANDROID_APPS -> Icons.Rounded.GridView
    DashAppId.SETTINGS -> Icons.Rounded.Settings
}

/**
 * Luxury Automotive Glass-Obsidian Card matching flagship cockpit previews:
 * - Brushed vertical obsidian gradient surface (#171C23 -> #0D1015) in OLED Night mode
 * - Subtle top-lit 1dp hairline border
 * - Optional luminous `topAccentBar` with soft top-down inner glow (like TPMS / OBD / Trip cards!)
 */
@Composable
fun DashCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    topAccentBar: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalDashPalette.current
    val shape = RoundedCornerShape(radius)
    val bgBrush = if (backgroundColor != null) {
        Brush.verticalGradient(listOf(backgroundColor, backgroundColor))
    } else if (p.dark) {
        Brush.verticalGradient(listOf(Color(0xFF171B22), Color(0xFF0E1116)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF6F8FA)))
    }
    val strokeBrush = if (borderColor != null) {
        Brush.verticalGradient(listOf(borderColor.copy(alpha = 0.85f), borderColor.copy(alpha = 0.35f)))
    } else if (p.dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.04f)))
    } else {
        Brush.verticalGradient(listOf(p.line, p.line.copy(alpha = 0.6f)))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, strokeBrush), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        if (topAccentBar != null) {
            // Soft radial top bloom + crisp 3dp neon accent stripe across the top edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(topAccentBar.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                topAccentBar.copy(alpha = 0.45f),
                                topAccentBar,
                                topAccentBar.copy(alpha = 0.45f)
                            )
                        )
                    )
            )
        }
        content()
    }
}

@Composable
fun DashPill(
    text: String,
    backgroundColor: Color,
    foregroundColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = foregroundColor, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = foregroundColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DashActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    danger: Boolean = false,
    height: Dp = 46.dp
) {
    val p = LocalDashPalette.current
    val shape = RoundedCornerShape(height / 2)
    val bgBrush = when {
        danger -> Brush.horizontalGradient(listOf(p.heat, Color(0xFFD93838)))
        accent -> Brush.horizontalGradient(listOf(p.acc, p.acc.copy(alpha = 0.85f)))
        else -> Brush.verticalGradient(listOf(Color(0xFF232831), Color(0xFF171B22)))
    }
    val fg = when {
        danger -> p.onAlert
        accent -> p.onAcc
        else -> p.tx
    }
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgBrush)
            .then(if (!accent && !danger) Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), shape) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Top-down vector Peugeot 206 hatchback car body silhouette showing live decoded doors,
 * trunk, hood, headlights, and turn indicators in glowing neon!
 */
@Composable
fun VehicleBodySilhouetteCanvas(
    body: VehicleBodyState,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        // Anatomically accurate Peugeot 206 hatchback proportion (~1 : 1.92)
        val bodyH = minOf(h * 0.84f, w * 1.38f)
        val bodyW = (bodyH * 0.50f).coerceAtMost(w * 0.56f)
        val left = cx - bodyW / 2f
        val top = cy - bodyH / 2f

        // Ambient underglow halo
        drawOval(
            brush = Brush.radialGradient(
                listOf((if (body.anyDoorOpen) p.heat else p.acc).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy),
                radius = bodyH * 0.62f
            ),
            topLeft = Offset(cx - bodyW * 1.1f, top - 16f),
            size = Size(bodyW * 2.2f, bodyH + 32f)
        )

        // 4 Subtle dark rubber wheels sticking slightly at fenders
        val wheelW = bodyW * 0.10f
        val wheelH = bodyH * 0.16f
        val wheelCol = Color(0xFF0A0D12)
        drawRoundRect(wheelCol, Offset(left - wheelW * 0.55f, top + bodyH * 0.14f), Size(wheelW, wheelH), CornerRadius(5f, 5f))
        drawRoundRect(wheelCol, Offset(left + bodyW - wheelW * 0.45f, top + bodyH * 0.14f), Size(wheelW, wheelH), CornerRadius(5f, 5f))
        drawRoundRect(wheelCol, Offset(left - wheelW * 0.55f, top + bodyH * 0.70f), Size(wheelW, wheelH), CornerRadius(5f, 5f))
        drawRoundRect(wheelCol, Offset(left + bodyW - wheelW * 0.45f, top + bodyH * 0.70f), Size(wheelW, wheelH), CornerRadius(5f, 5f))

        // Side mirrors (Peugeot 206 wing mirrors!)
        val mirrorY = top + bodyH * 0.30f
        drawOval(Color(0xFF2B3442), Offset(left - bodyW * 0.16f, mirrorY), Size(bodyW * 0.18f, bodyH * 0.045f))
        drawOval(Color(0xFF2B3442), Offset(left + bodyW - bodyW * 0.02f, mirrorY), Size(bodyW * 0.18f, bodyH * 0.045f))

        // Sculpted hatchback chassis body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2E3745), Color(0xFF1A2029), Color(0xFF12161D))),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(bodyW * 0.38f, bodyW * 0.38f)
        )
        drawRoundRect(
            color = if (body.anyDoorOpen) p.heat.copy(alpha = 0.85f) else p.acc.copy(alpha = 0.72f),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(bodyW * 0.38f, bodyW * 0.38f),
            style = Stroke(width = 2.6f)
        )

        // Hood sculptural crease lines
        drawLine(Color.White.copy(alpha = 0.10f), Offset(left + bodyW * 0.24f, top + bodyH * 0.08f), Offset(left + bodyW * 0.18f, top + bodyH * 0.26f), 1.5f)
        drawLine(Color.White.copy(alpha = 0.10f), Offset(left + bodyW * 0.76f, top + bodyH * 0.08f), Offset(left + bodyW * 0.82f, top + bodyH * 0.26f), 1.5f)

        // Tapered Front Windshield
        val ws = Path().apply {
            moveTo(left + bodyW * 0.12f, top + bodyH * 0.26f)
            lineTo(left + bodyW * 0.88f, top + bodyH * 0.26f)
            lineTo(left + bodyW * 0.80f, top + bodyH * 0.43f)
            lineTo(left + bodyW * 0.20f, top + bodyH * 0.43f)
            close()
        }
        drawPath(ws, Brush.verticalGradient(listOf(Color(0xFF0A0F18), Color(0xFF16202F))))
        drawPath(ws, Color.White.copy(alpha = 0.14f), style = Stroke(1.3f))

        // Roof panel highlight
        drawRoundRect(
            color = Color(0xFF232B36),
            topLeft = Offset(left + bodyW * 0.19f, top + bodyH * 0.45f),
            size = Size(bodyW * 0.62f, bodyH * 0.24f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Hatchback Rear Glass
        val rw = Path().apply {
            moveTo(left + bodyW * 0.20f, top + bodyH * 0.71f)
            lineTo(left + bodyW * 0.80f, top + bodyH * 0.71f)
            lineTo(left + bodyW * 0.86f, top + bodyH * 0.84f)
            lineTo(left + bodyW * 0.14f, top + bodyH * 0.84f)
            close()
        }
        drawPath(rw, Color(0xFF0A0F18))
        drawPath(rw, Color.White.copy(alpha = 0.12f), style = Stroke(1.2f))

        // Headlights & Taillights
        val hlColor = when {
            body.highBeamOn -> p.cool
            body.headlightsOn -> Color(0xFFFFF3B0)
            else -> Color(0xFF4C5666)
        }
        drawOval(hlColor, Offset(left + bodyW * 0.08f, top + bodyH * 0.035f), Size(bodyW * 0.24f, bodyH * 0.045f))
        drawOval(hlColor, Offset(left + bodyW * 0.68f, top + bodyH * 0.035f), Size(bodyW * 0.24f, bodyH * 0.045f))
        drawRoundRect(Color(0xFFAA2530), Offset(left + bodyW * 0.10f, top + bodyH * 0.93f), Size(bodyW * 0.22f, bodyH * 0.035f), CornerRadius(4f, 4f))
        drawRoundRect(Color(0xFFAA2530), Offset(left + bodyW * 0.68f, top + bodyH * 0.93f), Size(bodyW * 0.22f, bodyH * 0.035f), CornerRadius(4f, 4f))

        // Turn signal indicators
        if (body.leftTurnOn) {
            drawCircle(p.warn, 6.5f, Offset(left + 4f, top + bodyH * 0.08f))
            drawCircle(p.warn, 6.5f, Offset(left + 4f, top + bodyH * 0.92f))
        }
        if (body.rightTurnOn) {
            drawCircle(p.warn, 6.5f, Offset(left + bodyW - 4f, top + bodyH * 0.08f))
            drawCircle(p.warn, 6.5f, Offset(left + bodyW - 4f, top + bodyH * 0.92f))
        }

        // Hood / Trunk Open Alerts
        if (body.hoodOpen) {
            drawRoundRect(p.heat.copy(alpha = 0.55f), Offset(left + bodyW * 0.10f, top + bodyH * 0.06f), Size(bodyW * 0.80f, bodyH * 0.18f), CornerRadius(14f, 14f))
        }
        if (body.trunkOpen) {
            drawRoundRect(p.heat.copy(alpha = 0.68f), Offset(left + bodyW * 0.12f, top + bodyH * 0.84f), Size(bodyW * 0.76f, bodyH * 0.13f), CornerRadius(12f, 12f))
        }

        // 4 Swing-Out Door Wings
        val doorH = bodyH * 0.22f
        val frontY = top + bodyH * 0.31f
        val rearY = top + bodyH * 0.56f
        val swing = bodyW * 0.36f

        fun drawDoor(open: Boolean, isLeft: Boolean, yTop: Float) {
            val hingeX = if (isLeft) left else left + bodyW
            val endX = if (open) (if (isLeft) hingeX - swing else hingeX + swing) else hingeX
            val endY = yTop + doorH
            val col = if (open) p.heat else p.acc.copy(alpha = 0.50f)
            if (open) {
                val poly = Path().apply {
                    moveTo(hingeX, yTop)
                    lineTo(endX, endY - 4f)
                    lineTo(hingeX, endY)
                    close()
                }
                drawPath(poly, p.heat.copy(alpha = 0.32f))
            }
            drawLine(col, Offset(hingeX, yTop), Offset(endX, endY), strokeWidth = if (open) 6f else 3f, cap = StrokeCap.Round)
        }

        drawDoor(body.frontLeftDoorOpen, isLeft = true, yTop = frontY)
        drawDoor(body.frontRightDoorOpen, isLeft = false, yTop = frontY)
        drawDoor(body.rearLeftDoorOpen, isLeft = true, yTop = rearY)
        drawDoor(body.rearRightDoorOpen, isLeft = false, yTop = rearY)
    }
}
