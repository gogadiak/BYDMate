package com.bydmate.app.ui.home.graphite

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.bydmate.app.R
import com.bydmate.app.navdata.NavGuidanceHub
import com.bydmate.app.navdata.NavPackages
import com.bydmate.app.ui.home.common.fs
import com.bydmate.app.ui.home.common.px
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/* ---------------------------------------------------------------- «Yandex Navigator» (owner, 2026-11-30) */

/** How often the card re-reads the guidance hub while it is shown. */
private const val NAV_POLL_MS = 500L

/** The guidance hub's snapshot, re-read every [NAV_POLL_MS]; the card shows while it is active. */
@Composable
internal fun rememberGuidance(): NavGuidanceHub.Snapshot {
    // screens branch only: a demo route for the screenshot run.
    val demo = java.io.File(LocalContext.current.filesDir, "demo_nav").exists()
    val fake = NavGuidanceHub.Snapshot(
        active = true, distanceMeters = 350, road = "Ленинградский проспект", etaSeconds = 1_380,
        totalDistMeters = 18_400, speedLimit = 60, cameraDistanceMeters = 400,
    )
    var s by remember { mutableStateOf(if (demo) fake else NavGuidanceHub.snapshot()) }
    LaunchedEffect(Unit) {
        while (true) {
            s = if (demo) fake else NavGuidanceHub.snapshot()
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
 * Navigator's own maneuver icon, the distance to it and the road, a camera / speed limit, and
 * arrival, distance and time left. A tap opens the Navigator.
 */
@Composable
internal fun NavCard(s: NavGuidanceHub.Snapshot, modifier: Modifier) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val context = LocalContext.current
    val m = stringResource(R.string.home_gr_nav_m)
    val arrow = remember(s.maneuverPng) { s.maneuverPng?.decodeBitmap() }
    Column(
        modifier.grCard(p).clickable { openNavigator(context) }
            .padding(start = px(34), top = px(28), end = px(34), bottom = px(26)),
    ) {
        CardHeader(R.drawable.gr_ic_route, stringResource(R.string.home_gr_nav_title))
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = px(16)), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(px(176)).clip(RoundedCornerShape(px(24))).background(p.electric.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                if (arrow != null) {
                    Image(arrow, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(px(128)))
                } else {
                    GrIcon(R.drawable.gr_ic_route, 96f, p.electric)
                }
            }
            Spacer(Modifier.width(px(30)))
            Column(Modifier.weight(1f)) {
                Text(
                    if (s.distanceMeters > 0) navDistance(s.distanceMeters, lang, m) else "—",
                    maxLines = 1, softWrap = false,
                    style = grStyle(76f, 300, -2f, p.textPrimary).copy(lineHeight = fs(80f)),
                )
                if (s.road.isNotBlank()) {
                    Text(
                        s.road, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = grStyle(26f, 500, color = p.textPrimary, tnum = false).copy(lineHeight = fs(32f)),
                        modifier = Modifier.padding(top = px(8)),
                    )
                }
            }
            NavCamera(s)
        }
        NavBottom(s)
    }
}

/** Camera alert and/or speed limit, red-ringed like a road sign; nothing when neither is known. */
@Composable
private fun NavCamera(s: NavGuidanceHub.Snapshot) {
    val p = LocalGr.current
    val lang = LocalGrLang.current
    val m = stringResource(R.string.home_gr_nav_m)
    val hasCamera = s.cameraDistanceMeters > 0
    if (!hasCamera && s.speedLimit <= 0) return
    Row(
        Modifier.clip(RoundedCornerShape(px(18))).background(NAV_RED.copy(alpha = 0.10f)).padding(horizontal = px(16), vertical = px(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (s.speedLimit > 0) {
            Box(
                Modifier.size(px(44)).clip(CircleShape).background(NAV_RED).padding(px(4)).clip(CircleShape).background(Color(0xFF1A1E26)),
                contentAlignment = Alignment.Center,
            ) {
                Text(grInt(s.speedLimit, lang), maxLines = 1, softWrap = false, style = grStyle(17f, 700, color = p.textPrimary))
            }
        }
        if (hasCamera) {
            if (s.speedLimit > 0) Spacer(Modifier.width(px(10)))
            Text(
                stringResource(R.string.home_gr_nav_camera) + " · " + navDistance(s.cameraDistanceMeters, lang, m),
                maxLines = 1, softWrap = false, style = grStyle(18f, 500, color = Color(0xFFFF8A7A), tnum = false),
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
    InsetBox(20f, Modifier.fillMaxWidth().height(px(74))) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            cells.forEachIndexed { i, (value, label) ->
                if (i > 0) Box(Modifier.width(px(1)).fillMaxHeight().padding(vertical = px(14)).background(p.divider))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(value, maxLines = 1, softWrap = false, style = grStyle(26f, 500, color = p.textPrimary))
                    Text(label, maxLines = 1, softWrap = false, style = grStyle(15f, 400, color = p.textTertiary, tnum = false))
                }
            }
        }
    }
}

private val NAV_RED = Color(0xFFFF4D3A)

private fun ByteArray.decodeBitmap(): ImageBitmap? =
    runCatching { BitmapFactory.decodeByteArray(this, 0, size)?.asImageBitmap() }.getOrNull()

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
