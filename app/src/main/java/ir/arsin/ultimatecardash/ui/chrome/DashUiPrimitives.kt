package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.LocalDashPalette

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

@Composable
fun DashCard(
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalDashPalette.current
    val bg = backgroundColor ?: p.card
    val stroke = borderColor ?: if (p.dark) p.line.copy(alpha = 0.55f) else p.line.copy(alpha = 0.7f)
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(radius),
        color = bg,
        border = BorderStroke(1.dp, stroke),
        shadowElevation = if (p.shadows) 3.dp else 0.dp
    ) {
        Box(content = content)
    }
}

@Composable
fun DashPill(
    text: String,
    backgroundColor: Color,
    foregroundColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = foregroundColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = foregroundColor,
            fontSize = 13.sp,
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
    height: Dp = 48.dp
) {
    val p = LocalDashPalette.current
    val bg = when {
        danger -> p.heat
        accent -> p.acc
        else -> p.track
    }
    val fg = when {
        danger -> p.onAlert
        accent -> p.onAcc
        else -> p.tx
    }
    Row(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
