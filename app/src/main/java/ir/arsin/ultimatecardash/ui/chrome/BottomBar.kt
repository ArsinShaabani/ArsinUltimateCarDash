package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.DashUiState
import ir.arsin.ultimatecardash.core.KnobState
import ir.arsin.ultimatecardash.core.LocalDashPalette

/**
 * 76dp Godwit bottom bar:
 * Left Knob Hint | 5-App Dock + All Apps Launcher | Right Knob Hint.
 * Tapping either Knob Hint pops open its tactile on-screen rotary encoder panel.
 */
@Composable
fun BottomBar(
    state: DashUiState,
    onOpenApp: (DashAppId) -> Unit,
    onToggleLauncher: () -> Unit,
    onToggleKnobPanel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val dockApps = listOf(
        DashAppId.HOME,
        DashAppId.NAV,
        DashAppId.MEDIA,
        DashAppId.CARPLAY,
        DashAppId.SPORT,
        DashAppId.DIAG
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .background(if (p.dark) Color(0xFF0A0D11) else Color(0xFFFFFFFF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(if (p.dark) Color.White.copy(alpha = 0.08f) else p.line)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
        val hideHomeKnobHints = !state.launcherOpen &&
            state.activeApp == DashAppId.HOME &&
            state.onScreenKnobsMode == ir.arsin.ultimatecardash.core.OnScreenKnobsMode.PINNED_COCKPIT

        if (hideHomeKnobHints) {
            Spacer(Modifier.weight(1f))
        } else {
            KnobHintTile(
                knob = state.leftKnob,
                selected = state.knobPanelSide == 0,
                mirrored = false,
                onClick = { onToggleKnobPanel(0) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            for (app in dockApps) {
                val active = !state.launcherOpen && state.activeApp == app
                Box(
                    modifier = Modifier
                        .size(width = 62.dp, height = 56.dp)
                        .clip(CircleShape)
                        .then(
                            if (active) {
                                Modifier.background(
                                    Brush.radialGradient(
                                        listOf(p.acc.copy(alpha = 0.24f), Color.Transparent)
                                    )
                                )
                            } else Modifier
                        )
                        .clickable { onOpenApp(app) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(
                            imageVector = appIconFor(app),
                            contentDescription = app.labelEn,
                            tint = if (active) p.acc else p.tx2,
                            modifier = Modifier.size(26.dp)
                        )
                        if (active) {
                            Spacer(Modifier.height(4.dp))
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(p.acc))
                        }
                    }
                }
            }

            val launcherActive = state.launcherOpen || state.activeApp !in dockApps
            val lBg by animateColorAsState(if (launcherActive) p.accSoft else Color.Transparent, label = "launchBg")
            Box(
                modifier = Modifier
                    .size(width = 60.dp, height = 54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(lBg)
                    .clickable { onToggleLauncher() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "Launcher",
                    tint = if (launcherActive) p.acc else p.tx2,
                    modifier = Modifier.size(27.dp)
                )
            }
        }

        if (hideHomeKnobHints) {
            Spacer(Modifier.weight(1f))
        } else {
            KnobHintTile(
                knob = state.rightKnob,
                selected = state.knobPanelSide == 1,
                mirrored = true,
                onClick = { onToggleKnobPanel(1) },
                modifier = Modifier.weight(1f)
            )
        }
        }
    }
}

@Composable
private fun KnobHintTile(
    knob: KnobState,
    selected: Boolean,
    mirrored: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val ringCol by animateColorAsState(Color(0xFF000000L or knob.indicatorHex.toLong()), label = "knobRing")

    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) p.accSoft else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (mirrored) Arrangement.End else Arrangement.Start
    ) {
        if (!mirrored) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .border(4.dp, ringCol, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
        }

        Column(
            modifier = Modifier.weight(1f, fill = false),
            horizontalAlignment = if (mirrored) Alignment.End else Alignment.Start
        ) {
            Text(
                text = "${knob.name} · ${knob.value}${knob.unit}",
                color = p.tx,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (mirrored) TextAlign.End else TextAlign.Start
            )
            Text(
                text = knob.hint.ifBlank { "--" },
                color = p.tx2,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (mirrored) TextAlign.End else TextAlign.Start
            )
        }

        if (mirrored) {
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .border(4.dp, ringCol, CircleShape)
            )
        }
    }
}
