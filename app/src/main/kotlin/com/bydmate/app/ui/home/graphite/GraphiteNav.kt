package com.bydmate.app.ui.home.graphite

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.bydmate.app.R
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.navdata.NavManeuverCodes
import com.bydmate.app.navdata.NavPackages
import com.bydmate.app.ui.design.CardHeader
import com.bydmate.app.ui.design.FitText
import com.bydmate.app.ui.design.GrIcon
import com.bydmate.app.ui.design.GrLang
import com.bydmate.app.ui.design.GrType
import com.bydmate.app.ui.design.InsetBox
import com.bydmate.app.ui.design.LocalGr
import com.bydmate.app.ui.design.LocalGrLang
import com.bydmate.app.ui.design.caption
import com.bydmate.app.ui.design.fs
import com.bydmate.app.ui.design.grCard
import com.bydmate.app.ui.design.grPress
import com.bydmate.app.ui.design.grStyle
import com.bydmate.app.ui.design.px
import com.bydmate.app.ui.design.words
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/* ---------------------------------------------------------------- «Yandex Navigator» (owner, 2026-11-30) */

/** How often the card re-reads the guidance hub while it is shown. */
private const val NAV_POLL_MS = 500L

/** The guidance hub's snapshot, re-read every [NAV_POLL_MS]; the card shows while it is active. */
@Composable
internal fun rememberGuidance(): NavGuidanceHub.Snapshot {
    var s by remember { mutableStateOf(NavGuidanceHub.snapshot()) }
    LaunchedEffect(Unit) {
        while (true) {
            s = NavGuidanceHub.snapshot()
            delay(NAV_POLL_MS)
        }
    }
    return s
}

/** «350 м» / «1,2 км» / «12 км» in [lang]. */
internal fun navDistance(meters: Int, lang: GrLang, m: String): String = when {
    meters < 1_000 -> "${grInt(meters, lang)} $m"
    meters < 10_000 -> "${grDec(meters / 1_000.0, 1, lang)} ${lang.words.km}"
    else -> "${grInt((meters / 1_000.0).roundToInt(), lang)} ${lang.words.km}"
}

/** Arrival clock time «13:42», [etaSeconds] from [now]. */
internal fun navArrival(now: LocalTime, etaSeconds: Int): String =
    now.plusSeconds(etaSeconds.toLong()).format(DateTimeFormatter.ofPattern("HH:mm"))

/**
 * Route guidance from Yandex Navigator in the photo card's place, while a route runs: the
 * maneuver, the distance to it and the road, a camera / speed limit, and
 * arrival, distance and time left. A tap opens the Navigator. [narrow]: a side column's card, the road under the arrow.
 */
@Composable
internal fun NavCard(s: NavGuidanceHub.Snapshot, modifier: Modifier, narrow: Boolean = false) {
    val p = LocalGr.current
    val context = LocalContext.current
    Column(
        modifier.grPress { openNavigator(context) }.grCard(p)
            .padding(start = px(34), top = px(30), end = px(34), bottom = px(20)),
    ) {
        CardHeader(R.drawable.gr_ic_route, stringResource(R.string.home_gr_nav_title))
        val arrow = @Composable {
            Box(
                Modifier.size(px(176)).clip(RoundedCornerShape(px(24))).background(p.electric.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) { Maneuver(s.maneuverGaode) }
            Spacer(Modifier.width(px(30)))
        }
        if (narrow) {
            Row(Modifier.padding(top = px(16)), verticalAlignment = Alignment.CenterVertically) {
                arrow()
                NavDistance(s)
            }
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(end = px(24))) { NavRoad(s) }
                NavCamera(s)
            }
        } else {
            Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(16)), verticalAlignment = Alignment.CenterVertically) {
                arrow()
                Column(Modifier.weight(1f).padding(end = px(24)), Arrangement.spacedBy(px(8))) {
                    NavDistance(s)
                    NavRoad(s)
                }
                NavCamera(s)
            }
        }
        NavBottom(s)
    }
}

/** The distance to the maneuver, its unit small beside it. */
@Composable
private fun NavDistance(s: NavGuidanceHub.Snapshot) {
    val p = LocalGr.current
    val distance = if (s.distanceMeters > 0) navDistance(s.distanceMeters, LocalGrLang.current, stringResource(R.string.home_gr_nav_m)) else "—"
    Row {
        Text(
            distance.substringBeforeLast(' '), Modifier.alignByBaseline(), maxLines = 1, softWrap = false,
            style = grStyle(GrType.HERO, GrType.W_HERO, -2f, p.textPrimary).copy(lineHeight = fs(96f)),
        )
        Text(
            distance.substringAfterLast(' ', ""), Modifier.alignByBaseline().padding(start = px(14)), maxLines = 1, softWrap = false,
            style = grStyle(GrType.HERO_UNIT, 300, color = p.textSecondary),
        )
    }
}

@Composable
private fun NavRoad(s: NavGuidanceHub.Snapshot) {
    if (s.road.isBlank()) return
    Text(
        s.road, maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = grStyle(GrType.SMALL, GrType.W_LABEL, color = LocalGr.current.textPrimary, tnum = false).copy(lineHeight = fs(40f)),
    )
}

private val LEFT_TURNS = setOf(NavManeuverCodes.GAODE_LEFT, NavManeuverCodes.GAODE_SLIGHT_LEFT, NavManeuverCodes.GAODE_HARD_LEFT, NavManeuverCodes.GAODE_UTURN)

/**
 * The maneuver [gaode], the same one the glass shows. Drawn from the code and never from a picture in the
 * Navigator's notification: near a junction that picture is a lane, not the turn (owner, 2026-12-25).
 */
@Composable
internal fun Maneuver(gaode: Int) {
    val p = LocalGr.current
    val icon = when (gaode) {
        NavManeuverCodes.GAODE_STRAIGHT -> R.drawable.gr_nav_straight
        NavManeuverCodes.GAODE_LEFT, NavManeuverCodes.GAODE_RIGHT -> R.drawable.gr_nav_turn
        NavManeuverCodes.GAODE_SLIGHT_LEFT, NavManeuverCodes.GAODE_SLIGHT_RIGHT -> R.drawable.gr_nav_slight
        NavManeuverCodes.GAODE_HARD_LEFT, NavManeuverCodes.GAODE_HARD_RIGHT -> R.drawable.gr_nav_sharp
        NavManeuverCodes.GAODE_UTURN, NavManeuverCodes.GAODE_UTURN_RIGHT -> R.drawable.gr_nav_uturn
        in NavManeuverCodes.GAODE_ROUNDABOUT_ENTER..NavManeuverCodes.GAODE_ROUNDABOUT_EXIT + MAX_EXIT -> R.drawable.gr_nav_ring
        NavManeuverCodes.GAODE_ARRIVE, NavManeuverCodes.GAODE_WAYPOINT -> R.drawable.gr_ic_pin
        else -> return GrIcon(R.drawable.gr_ic_route, 96f, p.electric)
    }
    Box(Modifier.scale(scaleX = if (gaode in LEFT_TURNS) -1f else 1f, scaleY = 1f)) { GrIcon(icon, 128f, p.textPrimary) }
    val exit = gaode - NavManeuverCodes.GAODE_ROUNDABOUT_EXIT
    if (exit in 1..MAX_EXIT) Text("$exit", Modifier.offset(y = px(-9)), style = grStyle(38f, 700, color = p.textPrimary))
}

private const val MAX_EXIT = 10

/** Camera alert and/or speed limit, red-ringed like a road sign; nothing when neither is known. */
@Composable
private fun NavCamera(s: NavGuidanceHub.Snapshot) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val m = stringResource(R.string.home_gr_nav_m)
    val hasCamera = s.cameraDistanceMeters > 0
    if (!hasCamera && s.speedLimit <= 0) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(px(12))) {
        if (s.speedLimit > 0) {
            Box(
                Modifier.size(px(112)).clip(CircleShape).background(NAV_RED).padding(px(10)).clip(CircleShape).background(Color(0xFF1A1E26)),
                contentAlignment = Alignment.Center,
            ) {
                FitText(grInt(s.speedLimit, lang), grStyle(GrType.VALUE, GrType.W_VALUE, color = p.textPrimary), GrType.VALUE, GrType.CHIP, Modifier.padding(horizontal = px(12)))
            }
        }
        if (hasCamera) {
            Text(
                stringResource(R.string.home_gr_nav_camera) + " · " + navDistance(s.cameraDistanceMeters, lang, m),
                maxLines = 1, softWrap = false, style = grStyle(GrType.CHIP, GrType.W_LABEL, color = Color(0xFFFF8A7A), tnum = false),
            )
        }
    }
}

/** Arrival · distance left · time left, in a sunken strip. */
@Composable
private fun NavBottom(s: NavGuidanceHub.Snapshot) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val m = stringResource(R.string.home_gr_nav_m)
    val cells = listOf(
        (if (s.etaSeconds > 0) navArrival(LocalTime.now(), s.etaSeconds) else "—") to stringResource(R.string.home_gr_nav_arrival),
        (if (s.totalDistMeters > 0) navDistance(s.totalDistMeters, lang, m) else "—") to stringResource(R.string.home_gr_nav_left),
        (if (s.etaSeconds > 0) grDuration((s.etaSeconds + 59) / 60, lang) else "—") to stringResource(R.string.home_gr_nav_time_left),
    )
    InsetBox(20f, Modifier.fillMaxWidth().height(px(92))) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            cells.forEachIndexed { i, (value, label) ->
                if (i > 0) Box(Modifier.width(px(1)).fillMaxHeight().padding(vertical = px(14)).background(p.divider))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    FitText(value, grStyle(GrType.SMALL, GrType.W_SMALL, color = p.textPrimary), GrType.SMALL, GrType.NOTE, Modifier.padding(horizontal = px(8)))
                    Text(label, maxLines = 1, softWrap = false, style = grStyle(GrType.CAPTION, GrType.W_CAPTION, color = p.caption, tnum = false))
                }
            }
        }
    }
}

private val NAV_RED = Color(0xFFFF4D3A)

/** Brings the first installed app of [packages] to the front; false if none is installed. */
private fun openFirst(context: Context, packages: Collection<String>): Boolean {
    val pm = context.packageManager
    val intent = packages.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) } ?: return false
    return runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}

/** The route card's tap: the Navigator that guides, else Yandex Maps. */
internal fun openNavigator(context: Context) {
    if (!openFirst(context, NavPackages.YANDEX_NAVI)) openFirst(context, NavPackages.YANDEX_MAPS)
}

/** The photo card's tap (owner): Yandex Maps, else the Navigator. */
internal fun openMaps(context: Context) {
    if (!openFirst(context, NavPackages.YANDEX_MAPS)) openFirst(context, NavPackages.YANDEX_NAVI)
}
