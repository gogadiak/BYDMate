package com.bydmate.app.navdata

import android.util.Log
import com.bydmate.app.diagnostics.Trace
import com.bydmate.app.diagnostics.TraceArea
import kotlin.math.roundToInt

/** Unified guidance snapshot: ONE source of truth for both the HUD push loop and the
 *  voice agent's get_route_info. Written by NavA11yFeed (a11y thread) and the
 *  notification listener (binder thread), read from coroutines; hence @Synchronized
 *  writers and a @Volatile snapshot.
 *
 *  Semantics (donor-derived):
 *  - field-wise merge: a partial update never wipes known values;
 *  - active expires 90 s after the last update of any source;
 *  - speed limit has its own 30 s freshness (a limit sign must not outlive its road);
 *  - the maneuver has its own 30 s freshness (a passed turn must not outlive its balloon),
 *    counted only once a source spoke without a maneuver: silent sources expire nothing (#301);
 *  - a read naming another next street without a maneuver of its own drops the held one at
 *    once (#294: a stale arrow outlived its street); a read without a street keeps it (#198);
 *    a read still counting down to the held one confirms it: beside the lanes the Navigator's
 *    window hides its arrow and leaves the metres;
 *  - a read without a maneuver whose distance jumped up, by 50 m or more and to twice the held
 *    one or more, drops the held one at once too (#294); a rounding step never doubles it;
 *  - near its turn the held maneuver is counted down by the road the car drives ([onSpeed]): its metres
 *    go on while no source speaks, the arrow stays until the turn and goes [PASSED_M] past it; without
 *    a speed the 30 s rule above holds;
 *  - a Navigator-window read WITHOUT guidance widgets ends nothing, as in the donor: on some
 *    cars the window loses its widgets mid-route (issue #199), so only silence ends a route;
 *  - a read whose widgets are there but carry no text keeps the route alive (keepAlive).
 *
 *  A route's start and end are one HUD trace line each, the end followed by one route-summary
 *  line of [NavRouteStats] counters: reads and frames are counted, never traced one by one. */
@Suppress("TooManyFunctions") // the sources' writers, the expiries and the route's counters, kept in one place
object NavGuidanceHub {
    private const val TAG = "NavGuidanceHub"
    const val ACTIVE_TIMEOUT_MS = 90_000L
    const val SPEED_LIMIT_TIMEOUT_MS = 30_000L
    /** A camera nobody repeated is behind. The Navigator posts nothing while it is on screen: without an
     *  age the last camera of a minimized stretch kept the arrow off for the rest of the route. */
    const val CAMERA_TIMEOUT_MS = 30_000L
    /** Maneuver freshness. The donor holds an a11y maneuver 10 s (20 s while a distance
     *  is known) and then falls back to its SEPARATE notification-enum maneuver; here both
     *  lanes write one merged field, and the notification lane refreshes maneuverGaodeMs
     *  only when it parsed a maneuver AND a11y is not fresher - so the donor's window
     *  would drop the arrow during an a11y blind spell. 30 s, same as the speed limit.
     *  The age counts only once a source entered the hub without merging a maneuver after the
     *  held one was read (a read without a maneuver, a keep-alive, an empty or ignored
     *  notification, a no-guidance read): a car standing before its turn while the Navigator
     *  posts nothing keeps the arrow (#301) until [ACTIVE_TIMEOUT_MS] ends the route. */
    const val MANEUVER_TIMEOUT_MS = 30_000L
    /** The least rise of a maneuver-less read's distance over the held one that can mean the
     *  held turn is behind (#294); the read must also be at least twice the held distance. The
     *  margin alone is not enough: the Navigator rounds in steps that grow with the distance
     *  (100 m above 1 km, 1 km above 10 km), so a car standing at a rounding boundary reads
     *  1100 m and then 1200 m with nothing passed. A passed turn is close ahead when it goes,
     *  so the distance to the next maneuver multiplies it. */
    const val DISTANCE_JUMP_M = 50
    const val A11Y_PRIORITY_MS = 10_000L
    /** The car counts the turn down from here; further off the Navigator's figure is too round. */
    const val COUNT_FROM_M = 500
    /** How far past the turn the arrow goes: the last figure's rounding and the junction itself. */
    const val PASSED_M = 50
    /** Two speeds further apart than this leave the road between them unknown. */
    const val SPEED_GAP_MS = 5_000L

    enum class Source { A11Y, NOTIFICATION }

    data class Snapshot(
        val active: Boolean = false,
        val maneuverGaode: Int = 0,
        val maneuverGaodeMs: Long = 0L,
        val distanceMeters: Int = 0,
        val road: String = "",
        val etaSeconds: Int = 0,
        val totalDistMeters: Int = 0,
        val speedLimit: Int = 0,
        val speedLimitMs: Long = 0L,
        val lastUpdateMs: Long = 0L,
        val cameraAlert: String = "",
        val cameraDistanceMeters: Int = 0,
        val cameraIconPng: ByteArray? = null,
        // Where the held maneuver was read (#294): Source name and the raw input behind the code.
        val maneuverSource: String = "",
        val maneuverRaw: String = "",
    ) {
        /** A camera comes before the turn, or no turn is known: a turn is never hidden by a camera behind it. */
        val cameraAhead: Boolean
            get() = cameraAlert.isNotEmpty() && (maneuverGaode == 0 || cameraDistanceMeters in 1 until distanceMeters)
    }

    /** Rich notification payload (donor listener merge). applyCamera=false is the
     *  extras fallback - extras carry no camera info, previous camera state persists. */
    data class RichUpdate(
        val maneuverGaode: Int = 0,
        val distanceMeters: Int = 0,
        val road: String = "",
        val etaSeconds: Int = 0,
        val totalDistMeters: Int = 0,
        val cameraAlert: String = "",
        val cameraDistanceMeters: Int = 0,
        val cameraIconPng: ByteArray? = null,
        val applyCamera: Boolean = true,
        val maneuverRaw: String = "",
    )

    @Volatile private var current = Snapshot()
    @Volatile private var lastA11yMs = 0L
    private var lastNotifMs = 0L
    private var cameraMs = 0L
    private val stats = NavRouteStats()
    private var a11yBlindNow = false
    /** The last genuine next street, apart from the displayed road a current-street fallback
     *  also overwrites: the street-change drop compares against this one only (#294). */
    private var nextStreet = ""
    /** The source of the last read that set the distance: the distance-jump drop compares
     *  within one source only, the two round distances differently (#294). */
    private var distanceSource: Source? = null
    /** True once a source entered the hub without merging a maneuver since the held one was
     *  read: only then [MANEUVER_TIMEOUT_MS] applies (#301). */
    private var maneuverExpiryArmed = false
    /** The held maneuver's distance when it was last read or confirmed. */
    private var turnMeters = 0
    /** Metres driven since [drivenSinceMs], when the distance was last read; NaN = not known. */
    private var driven = Double.NaN
    private var drivenSinceMs = 0L
    private var speedMps = 0.0
    private var speedMs = 0L

    /** The HUD way (1..3) the output runs, 0 while it is off: for the route-summary line only. */
    @Volatile var hudWay: Int = 0

    /** [hudWay] label of the gateway-less path (#301, Amap adapter to the cluster card); not a way from settings. */
    const val WAY_AMAP_CLUSTER = 10

    /** When a window read last named the maneuver. The arrow has a freshness of its own: a window that
     *  gives the distance but no maneuver has none to win with, so the notification's is taken (#325). */
    private var lastA11yManeuverMs = 0L

    /** Trace id of the last guidance-off line: the cause a disarm that follows it links to. */
    @Volatile var lastOffTraceId: Long = 0L
        private set

    /** Used in all places where active is set to false so HUD/agent never see a stale camera overlay. */
    private fun deactivated(s: Snapshot): Snapshot = withoutCamera(s).copy(active = false)

    private fun withoutCamera(s: Snapshot): Snapshot =
        s.copy(cameraAlert = "", cameraDistanceMeters = 0, cameraIconPng = null)

    // @Synchronized because expiry writes back: an unsynchronized write here could
    // clobber a concurrent update() with a stale copy.
    @Synchronized
    fun snapshot(nowMs: Long = System.currentTimeMillis()): Snapshot {
        var s = current
        if (s.active && nowMs - s.lastUpdateMs > ACTIVE_TIMEOUT_MS) {
            val ended = s
            s = deactivated(s)
            current = s
            Log.i(TAG, "guidance inactive: no source updated for ${ACTIVE_TIMEOUT_MS / 1000}s")
            traceOff(OFF_SILENCE, ended, nowMs)
        }
        if (s.speedLimit > 0 && nowMs - s.speedLimitMs > SPEED_LIMIT_TIMEOUT_MS) {
            s = s.copy(speedLimit = 0)
            current = s
        }
        if (s.cameraAlert.isNotEmpty() && nowMs - cameraMs > CAMERA_TIMEOUT_MS) {
            s = withoutCamera(s)
            current = s
        }
        // A maneuver is never overwritten by a "no maneuver" read (the field-wise merge
        // keeps prev), so without an age limit a passed turn stays on the glass for the
        // rest of the route.
        // Distance is NOT reset - the donor keeps counting it down in that state too.
        metresLeft(s, nowMs)?.let { return counted(s, it, nowMs) }
        if (maneuverExpired(s, nowMs)) {
            if (s.active) {
                stats.expiries++
                Trace.event(TraceArea.HUD, "maneuver-expired", "after_s" to ((nowMs - s.maneuverGaodeMs) / 1000).toInt(),
                    "src" to s.maneuverSource.ifEmpty { "na" })
            }
            s = withoutManeuver(s)
            current = s
            Log.i(TAG, "maneuver expired: no maneuver read for ${MANEUVER_TIMEOUT_MS / 1000}s")
        }
        return s
    }

    /** The car's speed from its own poll, km/h: the road driven since the distance was read. */
    @Synchronized
    fun onSpeed(kmh: Double?, nowMs: Long = System.currentTimeMillis()) {
        val mps = kmh?.takeIf { it.isFinite() && it >= 0 }?.div(3.6)
        val known = mps != null && nowMs - speedMs in 0..SPEED_GAP_MS
        val seconds = (nowMs - maxOf(speedMs, drivenSinceMs)).coerceAtLeast(0L) / 1000.0
        driven = if (mps != null && known) driven + (mps + speedMps) / 2 * seconds else Double.NaN
        speedMps = mps ?: 0.0
        speedMs = if (mps != null) nowMs else 0L
    }

    /** Metres to the held turn by the road driven, below zero past it; null when it is far, when the last
     *  figure may be the next turn's, or while the speed is not known. */
    private fun metresLeft(s: Snapshot, nowMs: Long): Double? {
        val near = s.active && s.maneuverGaode > 0 && s.distanceMeters in 1..minOf(turnMeters, COUNT_FROM_M)
        return if (near && nowMs - speedMs <= SPEED_GAP_MS) (s.distanceMeters - driven).takeUnless { it.isNaN() } else null
    }

    /** [s] with [left] metres to its turn; [PASSED_M] past it the arrow goes. */
    private fun counted(s: Snapshot, left: Double, nowMs: Long): Snapshot {
        if (left >= -PASSED_M) return s.copy(distanceMeters = (left / ROUND_M).roundToInt().coerceAtLeast(0) * ROUND_M)
        stats.expiries++
        Trace.event(TraceArea.HUD, "maneuver-passed", "after_s" to ((nowMs - s.maneuverGaodeMs) / 1000).toInt(), "src" to s.maneuverSource.ifEmpty { "na" })
        Log.i(TAG, "maneuver passed: ${driven.roundToInt()} m driven since ${s.distanceMeters} m")
        return withoutManeuver(s).copy(distanceMeters = 0).also { current = it }
    }

    /** A read at [nowMs]: with a distance the road is counted from here; a new maneuver without one has none to count. */
    private fun countFrom(prev: Snapshot, maneuverGaode: Int, distanceMeters: Int, nowMs: Long) {
        if (distanceMeters <= 0 && (maneuverGaode <= 0 || maneuverGaode == prev.maneuverGaode)) return
        driven = if (distanceMeters > 0) 0.0 else Double.NaN
        drivenSinceMs = nowMs
    }

    /** The held maneuver is past [MANEUVER_TIMEOUT_MS] and a source spoke without one since it
     *  was read (#301); a route that ended takes its maneuver with it either way. */
    private fun maneuverExpired(s: Snapshot, nowMs: Long): Boolean {
        if (s.maneuverGaode <= 0 || nowMs - s.maneuverGaodeMs <= MANEUVER_TIMEOUT_MS) return false
        return maneuverExpiryArmed || !s.active
    }

    /** The stored active flag as it is, without applying any expiry: for field diagnostics that
     *  must not write hub state the way [snapshot] does. */
    fun isActiveNow(): Boolean = current.active

    @Synchronized
    fun update(data: NavGuidance, source: Source, nowMs: Long = System.currentTimeMillis()) {
        val nextRoad = if (data.roadIsNextStreet) data.road else ""
        val prev = heldAfter(data.maneuverGaode, nextRoad, data.distanceMeters, source, nowMs)
        if (!prev.active) {
            Log.i(TAG, "guidance active (source=$source)")
            traceOn(source, nowMs)
        } else {
            stats.refreshed(nowMs - prev.lastUpdateMs)
        }
        countRead(prev, data.maneuverGaode, data.distanceMeters)
        countFrom(prev, data.maneuverGaode, data.distanceMeters, nowMs)
        current = prev.copy(
            active = true,
            maneuverGaode = if (data.maneuverGaode > 0) data.maneuverGaode else prev.maneuverGaode,
            maneuverGaodeMs = if (data.maneuverGaode > 0) nowMs else prev.maneuverGaodeMs,
            maneuverSource = if (data.maneuverGaode > 0) source.label() else prev.maneuverSource,
            maneuverRaw = if (data.maneuverGaode > 0) data.maneuverRaw else prev.maneuverRaw,
            distanceMeters = if (data.distanceMeters > 0) data.distanceMeters else prev.distanceMeters,
            road = data.road.ifEmpty { prev.road },
            etaSeconds = if (data.etaSeconds > 0) data.etaSeconds else prev.etaSeconds,
            totalDistMeters = if (data.totalDistMeters > 0) data.totalDistMeters else prev.totalDistMeters,
            speedLimit = if (data.speedLimit > 0) data.speedLimit else prev.speedLimit,
            speedLimitMs = if (data.speedLimit > 0) nowMs else prev.speedLimitMs,
            lastUpdateMs = nowMs,
        )
        armExpiry(nowMs)
        if (source == Source.A11Y) noteA11yRead(data.maneuverGaode > 0, nowMs)
    }

    private fun noteA11yRead(withManeuver: Boolean, nowMs: Long) {
        stats.a11yGuidance++
        lastA11yMs = nowMs
        if (withManeuver) lastA11yManeuverMs = nowMs
    }

    /**
     * Rich notification entry (spec §6). While an a11y update is fresher than
     * A11Y_PRIORITY_MS the guidance fields are ignored (a11y wins the field race),
     * but side effects ALWAYS apply: active=true, lastUpdateMs, camera merge. Camera two-stage rule mirrors the donor listener:
     * alert replaces; empty alert clears distance/icon; non-empty keeps prev gaps.
     * While the fresh a11y reads name no maneuver (#325), the notification's arrow alone is taken;
     * the a11y fields stay.
     */
    @Synchronized
    fun updateFromNotification(rich: RichUpdate, nowMs: Long = System.currentTimeMillis()) {
        // #170: the first player notification after Alice interrupts guidance often has
        // no navigation payload at all (extras fallback returns an all-empty RichUpdate).
        // Activating the hub on that carries no maneuver/distance, so displayDistance()
        // clamps 0 up to its 11 m floor and the HUD flashes a bogus "11m". A truly empty
        // update must be a no-op: leave active/lastUpdateMs untouched.
        if (rich.maneuverGaode == 0 && rich.distanceMeters == 0 && rich.road.isEmpty() &&
            rich.etaSeconds == 0 && rich.totalDistMeters == 0 && rich.cameraAlert.isEmpty()
        ) {
            if (current.active) stats.notifEmpty++
            maneuverExpiryArmed = true
            return
        }
        val prev = current
        if (!prev.active) {
            Log.i(TAG, "guidance active (source=NOTIFICATION)")
            traceOn(Source.NOTIFICATION, nowMs)
        } else {
            stats.refreshed(nowMs - prev.lastUpdateMs)
        }
        lastNotifMs = nowMs
        if (rich.applyCamera) cameraMs = nowMs
        val a11yFresh = freshA11y(lastA11yMs, nowMs)
        val arrowOnly = a11yFresh && !freshA11y(lastA11yManeuverMs, nowMs) && rich.maneuverGaode > 0
        when {
            arrowOnly -> {
                stats.notifMan++
                countRead(prev, rich.maneuverGaode, 0)
                countFrom(prev, rich.maneuverGaode, 0, nowMs)
            }
            a11yFresh -> stats.notifIgnored++
            else -> {
                stats.notifRich++
                countRead(prev, rich.maneuverGaode, rich.distanceMeters)
                countFrom(prev, rich.maneuverGaode, rich.distanceMeters, nowMs)
            }
        }
        val base = guidanceFields(prev, rich, a11yFresh, arrowOnly, nowMs)
        current = base.copy(
            active = true,
            lastUpdateMs = nowMs,
            cameraAlert = if (rich.applyCamera) rich.cameraAlert else prev.cameraAlert,
            cameraDistanceMeters = when {
                !rich.applyCamera -> prev.cameraDistanceMeters
                rich.cameraAlert.isEmpty() -> 0
                else -> rich.cameraDistanceMeters.takeIf { it > 0 } ?: prev.cameraDistanceMeters
            },
            cameraIconPng = when {
                !rich.applyCamera -> prev.cameraIconPng
                rich.cameraAlert.isEmpty() -> null
                else -> rich.cameraIconPng ?: prev.cameraIconPng
            },
        )
        armExpiry(nowMs)
    }

    /** The held maneuver ages from the first read at [nowMs] that did not confirm it (#301). */
    private fun armExpiry(nowMs: Long) {
        maneuverExpiryArmed = current.maneuverGaodeMs != nowMs
        if (!maneuverExpiryArmed) turnMeters = current.distanceMeters
    }

    private fun freshA11y(readMs: Long, nowMs: Long): Boolean = readMs != 0L && nowMs - readMs <= A11Y_PRIORITY_MS

    /** The guidance fields a notification leaves: a fresh a11y read keeps its own, save the arrow
     *  of [arrowOnly] (#325); otherwise the notification merges field-wise after the drops. */
    private fun guidanceFields(
        prev: Snapshot, rich: RichUpdate, a11yFresh: Boolean, arrowOnly: Boolean, nowMs: Long,
    ): Snapshot {
        val held = if (a11yFresh) prev
            else heldAfter(rich.maneuverGaode, rich.road, rich.distanceMeters, Source.NOTIFICATION, nowMs)
        return when {
            // No drop on this lane: the a11y reads own the distance and drop or expire the arrow.
            arrowOnly -> prev.copy(
                maneuverGaode = rich.maneuverGaode,
                maneuverGaodeMs = nowMs,
                maneuverSource = Source.NOTIFICATION.label(),
                maneuverRaw = rich.maneuverRaw,
            )
            a11yFresh -> prev
            else -> held.copy(
                maneuverGaode = if (rich.maneuverGaode > 0) rich.maneuverGaode else held.maneuverGaode,
                maneuverGaodeMs = if (rich.maneuverGaode > 0) nowMs else held.maneuverGaodeMs,
                maneuverSource = if (rich.maneuverGaode > 0) Source.NOTIFICATION.label() else held.maneuverSource,
                maneuverRaw = if (rich.maneuverGaode > 0) rich.maneuverRaw else held.maneuverRaw,
                distanceMeters = if (rich.distanceMeters > 0) rich.distanceMeters else held.distanceMeters,
                road = rich.road.ifEmpty { held.road },
                etaSeconds = if (rich.etaSeconds > 0) rich.etaSeconds else held.etaSeconds,
                totalDistMeters = if (rich.totalDistMeters > 0) rich.totalDistMeters else held.totalDistMeters,
            )
        }
    }

    /** #294: what a read without a maneuver ([maneuverGaode] 0) says about the held one.
     *  - It names another next street: the turn is behind, its arrow goes now instead of after
     *    [MANEUVER_TIMEOUT_MS]. Without a street on either side nothing is known, as on cars whose
     *    reads carry it only now and then (#198); callers pass "" for a current-street fallback.
     *  - Its distance [jumped] up: the next maneuver is counted now, the arrow goes with its metres.
     *  - It is no further than the held turn was: still the same countdown, the turn read once more.
     *  Records [road] and [source] for the next read; a new maneuver takes its own street, "" when unknown. */
    private fun heldAfter(maneuverGaode: Int, road: String, distanceMeters: Int, source: Source, nowMs: Long): Snapshot {
        val prev = current
        val street = road.trim()
        val held = nextStreet
        val sameSource = distanceSource == source
        if (maneuverGaode > 0 || street.isNotEmpty()) nextStreet = street
        if (distanceMeters > 0) distanceSource = source
        if (maneuverGaode > 0 || prev.maneuverGaode <= 0) return prev
        val bothNamed = street.isNotEmpty() && held.isNotEmpty()
        return when {
            bothNamed && !sameStreet(street, held) -> dropped(prev, "next street changed", source)
            sameSource && jumped(prev, distanceMeters, nowMs) ->
                dropped(prev, "distance jumped up, ${prev.distanceMeters} m to $distanceMeters m", source)
            distanceMeters in 1..turnMeters -> prev.copy(maneuverGaodeMs = nowMs)
            else -> prev
        }
    }

    /** At least [DISTANCE_JUMP_M] further away AND at least twice as far, within one source: rounding
     *  steps grow with the distance and alone exceed the margin above 1 km, while a passed turn close
     *  ahead multiplies the distance. A maneuver already older than [MANEUVER_TIMEOUT_MS] is left to
     *  the expiry, which the read only arms. */
    private fun jumped(prev: Snapshot, distanceMeters: Int, nowMs: Long): Boolean =
        nowMs - prev.maneuverGaodeMs <= MANEUVER_TIMEOUT_MS && prev.distanceMeters > 0 &&
            distanceMeters - prev.distanceMeters >= DISTANCE_JUMP_M && distanceMeters >= 2 * prev.distanceMeters

    private fun dropped(prev: Snapshot, why: String, source: Source): Snapshot {
        Log.i(TAG, "maneuver dropped: $why without a maneuver " +
            "(held=${prev.maneuverGaode} from ${prev.maneuverSource.ifEmpty { "?" }}, read by ${source.label()})")
        if (prev.active) stats.drops++
        return withoutManeuver(prev)
    }

    private fun withoutManeuver(s: Snapshot): Snapshot = s.copy(maneuverGaode = 0, maneuverSource = "", maneuverRaw = "")

    /** The Navigator's window shortens what its notification spells out: «просп. Назарбаева» and
     *  «проспект Назарбаева», «б-р» and «бульвар». Word by word: equal, or one abbreviates the other. */
    private fun sameStreet(a: String, b: String): Boolean {
        val x = a.lowercase().split(' ')
        val y = b.lowercase().split(' ')
        return x.size == y.size && x.zip(y).all { (p, q) -> p == q || p.abbreviates(q) || q.abbreviates(p) }
    }

    private fun String.abbreviates(word: String): Boolean {
        val cut = indexOfFirst { it == '.' || it == '-' }
        return cut > 0 && word.startsWith(substring(0, cut)) && word.endsWith(substring(cut + 1))
    }

    private fun Source.label(): String = name.lowercase()

    /** A Navigator window still shows the guidance widgets but they carry no text (issue #199,
     *  the donor counts such a read as guidance): refreshes the liveness of a route that is
     *  active and not yet expired; never starts or revives one, and touches no other field. */
    @Synchronized
    fun keepAlive(nowMs: Long = System.currentTimeMillis()) {
        maneuverExpiryArmed = true
        val s = current
        if (!s.active || nowMs - s.lastUpdateMs > ACTIVE_TIMEOUT_MS) return
        stats.kept++
        stats.refreshed(nowMs - s.lastUpdateMs)
        current = s.copy(lastUpdateMs = nowMs)
    }

    /** Donor removal grace: called by the notification lane's deactivate check when
     *  the guidance notification is gone and nothing refreshed the hub for
     *  ACTIVE_TIMEOUT_MS. Fresh state = no-op. */
    @Synchronized
    fun deactivateFromNotificationGrace(nowMs: Long = System.currentTimeMillis()) {
        maneuverExpiryArmed = true
        val s = current
        if (!s.active) return
        if (nowMs - s.lastUpdateMs < ACTIVE_TIMEOUT_MS) return
        current = deactivated(s)
        Log.i(TAG, "guidance inactive: notification removed, grace expired")
        traceOff(OFF_NOTIF_GRACE, s, nowMs)
    }

    // Counters fed from outside the hub. Each counts only while a route is active, so a finished
    // route's counters stay as they were until the next route starts.

    /** NavA11yFeed: a navigator read without guidance. */
    @Synchronized
    fun countA11yNoGuidance() {
        maneuverExpiryArmed = true
        if (current.active) stats.a11yNoGuidance++
    }

    /** NavA11yFeed: navigator events flow but no window can be read ([blind] true), or it reads again. */
    @Synchronized
    fun a11yBlind(blind: Boolean, nowMs: Long = System.currentTimeMillis()) {
        a11yBlindNow = blind
        maneuverExpiryArmed = true
        if (!current.active) return
        if (blind) stats.blind(nowMs) else stats.seen(nowMs)
    }

    /** The notification listener: a navigator post that carried nothing for the hub. */
    @Synchronized
    fun countNotifEmpty() {
        maneuverExpiryArmed = true
        if (current.active) stats.notifEmpty++
    }

    /** HudPushLoop: one guidance frame and its fireEvent rc. */
    @Synchronized
    fun countFrame(rc: Int) {
        if (current.active) stats.frame(rc)
    }

    /** The route-summary fields of the current route, or of the last one once it ended, as one
     *  line for the dump. Applies no expiry and writes nothing. */
    @Synchronized
    fun routeSummary(nowMs: Long = System.currentTimeMillis()): String {
        if (stats.startMs == 0L) return "(no route)"
        val s = current
        return stats.describe(hudWay, if (s.active) nowMs else s.lastUpdateMs)
    }

    /** A read the hub took: a new maneuver, or a distance without a recognised maneuver. */
    private fun countRead(prev: Snapshot, maneuverGaode: Int, distanceMeters: Int) {
        if (maneuverGaode > 0 && maneuverGaode != prev.maneuverGaode) stats.maneuvers++
        if (UnknownManeuverGate.applies(distanceMeters, maneuverGaode) { true }) stats.unknown++
    }

    private fun traceOn(source: Source, nowMs: Long) {
        stats.reset(nowMs)
        // A route that starts while the a11y feed is blind (guided by notifications) counts it from here.
        if (a11yBlindNow) stats.blind(nowMs)
        Trace.event(TraceArea.HUD, "guidance-on", "src" to source.label())
    }

    /** The route's end, then its summary linked to it; [ended] is the route's last active state. */
    @Suppress("SpreadOperator") // one copy per route
    private fun traceOff(reason: String, ended: Snapshot, nowMs: Long) {
        val endMs = ended.lastUpdateMs
        val id = Trace.event(
            TraceArea.HUD, "guidance-off", "reason" to reason,
            "route_s" to ((endMs - stats.startMs).coerceAtLeast(0L) / 1000).toInt(),
            "last_a11y_ago_s" to agoS(lastA11yMs, nowMs), "last_notif_ago_s" to agoS(lastNotifMs, nowMs),
        )
        lastOffTraceId = id
        Trace.event(TraceArea.HUD, "route-summary", *stats.fields(hudWay, endMs).toTypedArray(), by = id)
    }

    /** Seconds since [ms], `na` when that source never fed the hub. */
    private fun agoS(ms: Long, nowMs: Long): Any = if (ms == 0L) "na" else ((nowMs - ms) / 1000).toInt()

    @Synchronized
    fun reset() {
        current = Snapshot()
        lastA11yMs = 0L
        lastNotifMs = 0L
        cameraMs = 0L
        lastOffTraceId = 0L
        a11yBlindNow = false
        nextStreet = ""
        distanceSource = null
        maneuverExpiryArmed = false
        turnMeters = 0
        driven = Double.NaN
        drivenSinceMs = 0L
        speedMps = 0.0
        speedMs = 0L
        lastA11yManeuverMs = 0L
        stats.reset(0L)
    }

    /** The Navigator's own step close to a turn. */
    private const val ROUND_M = 10
    private const val OFF_SILENCE = "silence-90s"
    private const val OFF_NOTIF_GRACE = "notif-grace"
}
