package com.bydmate.app.ui.widget

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Battery6Bar
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bydmate.app.R
import com.bydmate.app.data.nativestack.VehicleKind
import com.bydmate.app.domain.BatteryThresholds
import com.bydmate.app.ui.theme.AccentGreen
import com.bydmate.app.ui.theme.CardSurface
import com.bydmate.app.ui.theme.SocRed
import com.bydmate.app.ui.theme.SocYellow
import com.bydmate.app.ui.theme.TextMuted
import com.bydmate.app.ui.theme.TextPrimary

/**
 * Owner's layout (gogadiak, 2026-11-29) — 3 rows, each cell a colored badge + label on top and the
 * value below; English labels, orange accent, border colored by charge as before.
 *
 * Row 1: Total range (orange, large) · Battery % + range · Fuel % + range.
 * Row 2: Engine rpm (0 with the engine off) · Coolant °C · Battery °C.
 * Row 3: Motor front / rear °C · Inverter front / rear °C.
 *
 * Every value the car does not report is a dash, never a made-up number.
 */
@Composable
fun FloatingWidgetView(
    data: WidgetData,
    alpha: Float,
    scaleFactor: Float = 1.0f,
    listening: Boolean = false,
) {
    val status = widgetStatus(data.soc, data.voltage12v)
    val borderColor = when (status) {
        Status.OK -> AccentGreen
        Status.WARN -> SocYellow
        Status.CRIT -> SocRed
        Status.NO_DATA -> TextMuted.copy(alpha = 0.4f)
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density * scaleFactor,
        fontScale = baseDensity.fontScale,
    )

    // Snake border while a continuous voice session (Wave B) is listening; unchanged static
    // border otherwise. The status color is preserved either way.
    val borderModifier = if (listening) {
        val phase = rememberSnakePhase()
        Modifier.drawBehind { drawSnakeBorder(color = borderColor, phase = phase) }
    } else {
        Modifier.border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Column(
            modifier = Modifier
                .alpha(alpha.coerceIn(0.3f, 1.0f))
                .size(width = WidgetButtonLayout.PANEL_WIDTH_DP.dp, height = WidgetButtonLayout.PANEL_HEIGHT_DP.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(14.dp))
                .background(CardSurface, RoundedCornerShape(14.dp))
                .then(borderModifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Cell(Icons.Outlined.Route, "Total", WColor.total, Modifier.weight(1f)) {
                    Value(widgetRangeText(data.totalRangeKm), "km", hero = true)
                }
                Cell(Icons.Outlined.Battery6Bar, "Battery", WColor.battery, Modifier.weight(1f)) {
                    Value(widgetFuelPercentText(data.soc), widgetSubKm(data.evRangeKm))
                }
                Cell(Icons.Outlined.LocalGasStation, "Fuel", WColor.fuel, Modifier.weight(1f)) {
                    Value(widgetFuelPercentText(data.fuelPercent), widgetSubKm(data.fuelRangeKm))
                }
            }
            WidgetDivider()
            Row(Modifier.fillMaxWidth()) {
                Cell(Icons.Outlined.Settings, "Engine", WColor.engine, Modifier.weight(1f)) {
                    Value(data.engineRpm?.toString() ?: "—", "rpm")
                }
                Cell(Icons.Outlined.Thermostat, "Coolant", WColor.coolant, Modifier.weight(1f)) {
                    Value(data.coolantC?.toString() ?: "—", "°C")
                }
                Cell(Icons.Outlined.Battery6Bar, "Battery", WColor.battery, Modifier.weight(1f)) {
                    Value(data.batteryTempC?.toString() ?: "—", "°C")
                }
            }
            WidgetDivider()
            Row(Modifier.fillMaxWidth()) {
                Cell(Icons.Outlined.Bolt, "Motor F/R", WColor.motor, Modifier.weight(1f)) {
                    Value(widgetPairText(data.motorFrontC, data.motorRearC), null)
                }
                Cell(Icons.Outlined.Memory, "Inverter F/R", WColor.inverter, Modifier.weight(1f)) {
                    Value(widgetPairText(data.inverterFrontC, data.inverterRearC), null)
                }
            }
        }
    }
}

/** Everything the widget draws; null = the car did not report it (a dash on screen). */
@androidx.compose.runtime.Immutable
data class WidgetData(
    val soc: Int? = null,
    val evRangeKm: Int? = null,
    val fuelPercent: Int? = null,
    val fuelRangeKm: Int? = null,
    val engineRpm: Int? = null,
    val coolantC: Int? = null,
    val batteryTempC: Int? = null,
    val motorFrontC: Int? = null,
    val motorRearC: Int? = null,
    val inverterFrontC: Int? = null,
    val inverterRearC: Int? = null,
    val voltage12v: Double? = null,
) {
    /** Electric + fuel range; null only when the car reports neither. */
    val totalRangeKm: Int?
        get() = if (evRangeKm == null && fuelRangeKm == null) null else (evRangeKm ?: 0) + (fuelRangeKm ?: 0)
}

/** Per-category badge colors of the owner's layout. */
private object WColor {
    val total = Color(0xFFFB923C)
    val battery = Color(0xFF22C55E)
    val fuel = Color(0xFFFBBF24)
    val engine = Color(0xFF3B82F6)
    val coolant = Color(0xFF38BDF8)
    val motor = Color(0xFFA78BFA)
    val inverter = Color(0xFF2DD4BF)
    val badgeInk = Color(0xFF0D1016)
}

/** Badge + colored label on top, the value below. */
@Composable
private fun Cell(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier,
    value: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(18.dp).background(color, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = WColor.badgeInk, modifier = Modifier.size(13.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = color,
                maxLines = 1,
                softWrap = false,
            )
        }
        value()
    }
}

/** Main number (white; orange and larger for the hero) with an optional muted tail. */
@Composable
private fun Value(main: String, tail: String?, hero: Boolean = false) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = main,
            fontSize = if (hero) 24.sp else 19.sp,
            fontWeight = if (hero) FontWeight.ExtraBold else FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = if (hero) WColor.total else TextPrimary,
            maxLines = 1,
            softWrap = false,
        )
        if (tail != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = tail,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = TextMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

/** "~570" or a dash. */
internal fun widgetRangeText(km: Int?): String = km?.let { "~$it" } ?: "~—"

/** "~90 km" tail under a percent, or null when the range is unknown. */
internal fun widgetSubKm(km: Int?): String? = km?.let { "~$it km" }

/** "32° / 28°", a dash for each missing side. */
internal fun widgetPairText(front: Int?, rear: Int?): String =
    "${front?.let { "$it°" } ?: "—"} / ${rear?.let { "$it°" } ?: "—"}"

internal const val TRIP_DISTANCE_TREND_THRESHOLD_KM = 0.3

// ---- Snake border (Wave B listening indication) ----

private const val SNAKE_PERIOD_MS = 1200
private const val SNAKE_FRACTION = 0.35f
private val SNAKE_STROKE_WIDTH = 2.5.dp
private val SNAKE_CORNER_RADIUS = 14.dp

/** Loops phase 0f..1f every [SNAKE_PERIOD_MS] -- the moving segment's position along the border. */
@Composable
private fun rememberSnakePhase(): Float {
    val transition = rememberInfiniteTransition(label = "widgetSnake")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(SNAKE_PERIOD_MS, easing = LinearEasing)),
        label = "widgetSnakePhase",
    )
    return phase
}

/** Draws a dim full outline plus a brighter moving segment on top, tracing the same rounded-rect
 *  the static border() would have drawn. Pure DrawScope logic (no Compose state) so it only needs
 *  [phase] as input. */
private fun DrawScope.drawSnakeBorder(color: Color, phase: Float) {
    val strokeWidthPx = SNAKE_STROKE_WIDTH.toPx()
    val cornerPx = SNAKE_CORNER_RADIUS.toPx()
    val path = Path().apply {
        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(cornerPx)))
    }
    val measure = PathMeasure().apply { setPath(path, forceClosed = true) }
    val length = measure.length

    drawPath(path, color = color.copy(alpha = 0.25f), style = Stroke(width = strokeWidthPx))

    val (start, end) = snakeSegment(phase, length, SNAKE_FRACTION)
    val segment = Path()
    if (end >= start) {
        measure.getSegment(start, end, segment, true)
    } else {
        // Wrapped past the path's end -- draw tail then head so the segment stays visually
        // continuous across the 0-length seam instead of jumping.
        measure.getSegment(start, length, segment, true)
        measure.getSegment(0f, end, segment, true)
    }
    drawPath(segment, color = color, style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round))
}

/** Pure fractional-position math, kept separate from DrawScope so it's unit-testable without a
 *  Compose runtime. Returns (start, end) offsets along a path of [length], both in [0, length];
 *  end < start signals the segment wrapped past the path's end (see drawSnakeBorder). */
internal fun snakeSegment(phase: Float, length: Float, fraction: Float): Pair<Float, Float> {
    if (length <= 0f) return 0f to 0f
    val start = phase.mod(1f) * length
    val segmentLength = fraction * length
    val rawEnd = start + segmentLength
    val end = if (rawEnd > length) rawEnd - length else rawEnd
    return start to end
}

@Composable
private fun WidgetDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(TextMuted.copy(alpha = 0.22f)),
    )
}

internal fun formatDurationShort(context: Context, sessionStartedAt: Long?): String {
    if (sessionStartedAt == null) return "—"
    val elapsed = System.currentTimeMillis() - sessionStartedAt
    val totalMin = (elapsed / 60_000L).toInt().coerceAtLeast(0)
    val hours = totalMin / 60
    val minutes = totalMin % 60
    // Compact form in hours mode ("1ч 25м") keeps label narrow enough to fit in
    // the top row's 1/3-width slot alongside trip distance and cabin temp.
    return if (hours > 0) {
        context.getString(R.string.widget_duration_hours, hours, minutes)
    } else {
        context.getString(R.string.widget_duration_minutes, minutes)
    }
}

internal fun formatTripKm(context: Context, km: Double?): String {
    if (km == null || km.isNaN() || km.isInfinite() || km < 0.0) return "—"
    return context.getString(R.string.widget_trip_km_value, km)
}

/**
 * Range-per-percent: how many km the current range estimate buys per 1% SOC.
 * Reuses the already-computed [rangeKm] (same trend-aware logic feeding the
 * big number) divided by [soc] — no separate recomputation. Returns null
 * (rendered as "—") for missing/zero SOC or a non-finite range.
 */
internal fun widgetKmPerPercent(rangeKm: Double?, soc: Int?): Double? {
    if (rangeKm == null || soc == null || soc <= 0) return null
    if (rangeKm.isNaN() || rangeKm.isInfinite() || rangeKm < 0.0) return null
    return rangeKm / soc
}

/** The fuel slots replace km/% and the consumption only on a confirmed hybrid. */
internal fun widgetShowsFuel(kind: VehicleKind): Boolean = kind == VehicleKind.HYBRID

/** Top right slot on a hybrid: the tank level as the car reports it. */
internal fun widgetFuelPercentText(fuelPercent: Int?): String = fuelPercent?.let { "$it%" } ?: "—"

/** Middle right slot on a hybrid: the car's range on fuel, km without the unit. */
internal fun widgetFuelRangeText(fuelRangeKm: Int?): String = fuelRangeKm?.toString() ?: "—"

internal fun formatKmPerPercent(context: Context, value: Double?): String {
    if (value == null) return "—"
    return context.getString(R.string.widget_km_per_percent, value)
}

// ---- Status model (covered by WidgetStatusTest) ----

internal enum class Status { OK, WARN, CRIT, NO_DATA }

internal fun widgetStatus(soc: Int?, v12: Double?): Status {
    if (soc == null && v12 == null) return Status.NO_DATA
    val socStatus = when {
        soc == null -> Status.NO_DATA
        soc < BatteryThresholds.SOC_CRIT -> Status.CRIT
        soc < BatteryThresholds.SOC_WARN -> Status.WARN
        else -> Status.OK
    }
    val vStatus = when {
        v12 == null -> Status.OK
        v12 < BatteryThresholds.V12_CRIT -> Status.CRIT
        v12 < BatteryThresholds.V12_WARN -> Status.WARN
        else -> Status.OK
    }
    return listOf(socStatus, vStatus)
        .filter { it != Status.NO_DATA }
        .maxByOrNull { severity(it) }
        ?: Status.NO_DATA
}

private fun severity(s: Status): Int = when (s) {
    Status.NO_DATA -> -1
    Status.OK -> 0
    Status.WARN -> 1
    Status.CRIT -> 2
}
