package ir.arsin.ultimatecardash.ui.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.arsin.ultimatecardash.core.DashAppId
import ir.arsin.ultimatecardash.core.LocalDashPalette
import ir.arsin.ultimatecardash.core.LocalPersianMode

/**
 * Clean Godwit 2-row responsive automotive launcher grid (20 apps, knob-selectable).
 */
@Composable
fun LauncherGrid(
    selectedIndex: Int,
    onOpenApp: (DashAppId) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalDashPalette.current
    val fa = LocalPersianMode.current
    val apps = DashAppId.entries

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bg)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(apps) { index, app ->
                val selected = index == selectedIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onOpenApp(app) }
                        .padding(vertical = 6.dp)
                ) {
                    DashCard(
                        modifier = Modifier.size(78.dp),
                        radius = 24.dp,
                        backgroundColor = if (selected) p.acc else p.card,
                        borderColor = if (selected) p.acc else p.line.copy(alpha = 0.6f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = appIconFor(app),
                                contentDescription = app.labelEn,
                                tint = if (selected) p.onAcc else p.tx,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = if (fa) app.labelFa else app.labelEn,
                        color = if (selected) p.acc else p.tx,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
