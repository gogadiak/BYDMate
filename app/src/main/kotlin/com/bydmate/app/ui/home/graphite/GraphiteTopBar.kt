package com.bydmate.app.ui.home.graphite

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bydmate.app.R
import com.bydmate.app.ui.design.Chip
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.blurPaint
import com.bydmate.app.ui.design.grPill
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.highlight
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.home.HomeData
import com.bydmate.app.ui.home.LocalAppTabs
import com.bydmate.app.ui.home.Screen
import com.bydmate.app.ui.home.cdrive.ReadyLamp
import com.bydmate.app.ui.home.cdrive.ReadyShown
import java.time.LocalDate
import kotlinx.coroutines.delay

/* ---------------------------------------------------------------- top bar */

private const val DATE_TICK_MS = 60_000L
private const val LAMP_TICK_MS = 250L

/** The bar's left end: the date, the drive mode and, while it runs, the engine. */
@Composable
internal fun TopBarStart(data: HomeData) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val today = rememberToday()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(14))) {
        // No clock: the car's own status bar shows the time.
        Text(grDate(today, lang), maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, GrType.W_CHIP, color = p.textSecondary), modifier = Modifier.padding(end = px(20)))
        // Owner (2026-11-30): the mode, always there, comes first; the engine chip, shown only while it
        // runs, after it. A terrain mode is highlighted with its own icon and name.
        val terrain = isTerrain(data.driveProfile)
        val names = terrainNames()
        modeChip(data.driveMode, data.driveProfile) { names[it] }?.let { text ->
            if (terrain) {
                Chip(text, tint = TERRAIN_TINT, lead = { GrIcon(R.drawable.gr_ic_mountain, 24f, TERRAIN_TINT) })
            } else {
                Chip(text, lead = { GrIcon(R.drawable.gr_ic_leaf, 24f, p.electric) })
            }
        }
        engineChip(data.engineRpm, lang)?.let { text ->
            Chip(text, lead = { GrIcon(R.drawable.gr_ic_engine, 26f, p.fuel) })
        }
    }
}

/** Its right end: the pages and the car's power state. */
@Composable
internal fun TopBarEnd(data: HomeData, online: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(px(14))) {
        HomeTabs()
        // The car's power state is the link cue too: no link, no state to trust.
        if (online) PowerChip(data.powerState) else OfflineChip()
    }
}

/** Home · Automation · Settings, left of the power chip (owner, 2026-11-30: no bottom bar). */
@Composable
private fun HomeTabs() {
    val p = LocalGr.current
    val model = LocalAppTabs.current
    Row(
        Modifier.height(px(56)).grPill(p.chip, p.chipEdge, 28f).padding(horizontal = px(4)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Screen.entries.forEach { screen ->
            val on = screen.route == model.selectedRoute
            val color = if (on) p.highlight else p.textSecondary
            Row(
                Modifier
                    .height(px(48))
                    .clip(RoundedCornerShape(px(24)))
                    .background(if (on) p.highlight.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { if (!on) model.onSelect(screen.route) }
                    .padding(horizontal = px(22)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(screen.icon, contentDescription = null, tint = color, modifier = Modifier.size(px(26)))
                Spacer(Modifier.width(px(10)))
                Text(stringResource(screen.labelRes), maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, 500, color = color))
            }
        }
    }
}

/** Power chip: a glowing Electric dot while on, a TextTertiary dot when off; hidden when unknown. */
@Composable
private fun PowerChip(powerState: Int?) {
    val p = LocalGr.current
    val shown = rememberReadyLamp(powerState)
    if (powerState == null) return
    val text = powerChip(
        when (shown) {
            ReadyShown.READY -> 2
            ReadyShown.ON -> 1
            ReadyShown.OFF -> 0
        },
        LocalGrLang.current,
    ) ?: return
    // «Включен · Ready» → «Включен» + «· Ready» (the quieter part).
    val main = text.substringBefore(" · ")
    val note = text.removePrefix(main).trim().ifEmpty { null }
    val on = shown != ReadyShown.OFF
    Chip(main, note = note, lead = { StatusDot(if (on) p.electric else p.textTertiary, glow = on) })
}

/** A 10 × 10 status dot, with a 10 px glow of its own colour when [glow]. */
@Composable
private fun StatusDot(color: Color, glow: Boolean) {
    Box(
        Modifier.size(px(10)).drawWithCache {
            val u = px(1).toPx()
            val r = size.minDimension / 2
            val halo = if (glow) blurPaint(color, 10 * u) else null
            onDrawBehind {
                if (halo != null) drawIntoCanvas { it.nativeCanvas.drawCircle(center.x, center.y, r, halo) }
                drawCircle(color, r)
            }
        },
    )
}

/** In place of the power chip while the car does not answer: a dim dot and «Нет связи». */
@Composable
private fun OfflineChip() {
    val p = LocalGr.current
    Chip(stringResource(R.string.home_gr_offline), lead = { StatusDot(p.textTertiary, glow = false) })
}

/** Local date, re-read once a minute while the screen is started. */
@Composable
private fun rememberToday(): LocalDate {
    var now by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = LocalDate.now()
                delay(DATE_TICK_MS)
            }
        }
    }
    return now
}

/**
 * The lamp for [powerState] (as CdHeader): a rise shows at once, a fall only after 2 s, so the
 * ~0.6 s dip of pressing start on a running car does not blink «Выключен».
 */
@Composable
private fun rememberReadyLamp(powerState: Int?): ReadyShown {
    val lamp = remember { ReadyLamp(holdMs = 2_000) }
    val power by rememberUpdatedState(powerState)
    var shown by remember { mutableStateOf(lamp.update(powerState, SystemClock.elapsedRealtime())) }
    LaunchedEffect(powerState) { shown = lamp.update(powerState, SystemClock.elapsedRealtime()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                shown = lamp.update(power, SystemClock.elapsedRealtime())
                delay(LAMP_TICK_MS)
            }
        }
    }
    return shown
}

/** Amber of a terrain (off-road) mode chip. */
private val TERRAIN_TINT = Color(0xFFF5B83D)

/** Terrain mode names in the app's language, by the car's mode name. */
@Composable
private fun terrainNames(): Map<String, String> = mapOf(
    "SNOW" to stringResource(R.string.home_gr_terrain_snow),
    "SAND" to stringResource(R.string.home_gr_terrain_sand),
    "MUD" to stringResource(R.string.home_gr_terrain_mud),
    "MOUNTAIN" to stringResource(R.string.home_gr_terrain_mountain),
    "ROCK" to stringResource(R.string.home_gr_terrain_rock),
    "SMART" to stringResource(R.string.home_gr_terrain_smart),
)

/** True when [profile] is an off-road (terrain) mode: SNOW, SAND, MUD, MOUNTAIN, ROCK, SMART. */
internal fun isTerrain(profile: String?): Boolean =
    profile != null && com.bydmate.app.data.vehicle.DriveMode.entries.firstOrNull { it.name == profile }?.terrain == true
