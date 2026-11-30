@file:Suppress("TooManyFunctions") // pure steering-wheel key gates

package com.bydmate.app.cluster

/**
 * Right steering-wheel star, SHORT press (KEYCODE_AUTO_R_CUSTOM_KEY). Validated on Leopard 3:
 * short=351, long=352 are DIFFERENT keycodes the MCU emits, so a long-press never matches the
 * trigger and reaches the native hold-menu. This is the DEFAULT trigger; the user may reassign it.
 */
const val RIGHT_STAR_KEYCODE = 351

/**
 * Keycodes that must NOT be assignable as the trigger — assigning one would steal an important or
 * safety-critical function while the feature is on. Pure literals (no android.view.KeyEvent import)
 * so this module stays unit-testable without Robolectric. Numbers are the standard Android keycodes.
 */
val NON_ASSIGNABLE_KEYCODES: Set<Int> = setOf(
    24, // KEYCODE_VOLUME_UP
    25, // KEYCODE_VOLUME_DOWN
    26, // KEYCODE_POWER
    4,  // KEYCODE_BACK
    3,  // KEYCODE_HOME
    82, // KEYCODE_MENU
    5,  // KEYCODE_CALL
    6,  // KEYCODE_ENDCALL
    310, // 360-view button (parking cameras) — code from OpenBYD
    309, // cluster carousel (native widget switch) on Leopard 3
)

/** True if [keyCode] may be assigned to a rule (not in [NON_ASSIGNABLE_KEYCODES]). */
fun isAssignable(keyCode: Int): Boolean = keyCode !in NON_ASSIGNABLE_KEYCODES

/**
 * What the a11y filter should do while LEARNING a new trigger. The service consumes the event in
 * ALL three cases (so the captured button's native action never fires mid-learn); the difference is
 * the side effect:
 * - CAPTURE: an assignable key was pressed — publish it and leave learn mode.
 * - REJECT:  a blocked key (system / 360-view / carousel) was pressed — surface "can't assign",
 *            stay in learn mode for another try.
 * - CONSUME: a non-down edge (UP/MULTIPLE) — swallow silently, no side effect.
 */
enum class LearnAction { CAPTURE, REJECT, CONSUME }

/**
 * Pure learn-mode gate. Called by the service only while learn mode is active.
 * Only the DOWN edge decides CAPTURE vs REJECT (via [isAssignable]); other edges are CONSUME.
 */
fun learnDecision(keyCode: Int, isDown: Boolean): LearnAction {
    if (!isDown) return LearnAction.CONSUME
    return if (isAssignable(keyCode)) LearnAction.CAPTURE else LearnAction.REJECT
}

/**
 * How long after a learned key's DOWN another key still counts as the same press. Some buttons
 * send two keycodes per press (Atto 3 mic button: 304, plus 327 that the stock assistant reacts to).
 */
const val LEARN_COMPANION_WINDOW_MS = 300L

/**
 * Pure gate for the key right after a learn CAPTURE: true when [keyCode] is a companion of the
 * learned [primaryKeyCode] press — a DOWN of a different, assignable key within
 * [LEARN_COMPANION_WINDOW_MS] of the primary's last edge ([learnWindowAnchor]). Times are the
 * events' uptime millis.
 */
fun isLearnCompanion(keyCode: Int, isDown: Boolean, primaryKeyCode: Int, primaryAtMs: Long, nowMs: Long): Boolean =
    isDown && keyCode != primaryKeyCode && isAssignable(keyCode) &&
        nowMs - primaryAtMs in 0..LEARN_COMPANION_WINDOW_MS

/**
 * Start of the companion window after this key event: any edge of the learned key restarts it, so
 * a companion sent after the primary's UP (Atto 3: 327 DOWN 3-59 ms after 304 UP) is caught
 * however long the button was held. Another key leaves the window where it was.
 */
fun learnWindowAnchor(keyCode: Int, primaryKeyCode: Int, anchorMs: Long, eventMs: Long): Long =
    if (keyCode == primaryKeyCode) eventMs else anchorMs

/** What the a11y filter should do with a key bound to an automation rule. */
enum class SteeringKeyDecision { FIRE, CONSUME, PASS_THROUGH }

/**
 * Pure gate for a steering-wheel key the user bound to an automation rule (trigger kind
 * `steering_key`). [assigned] comes from the engine's cached keycode set.
 * - not assigned → PASS_THROUGH (native function intact).
 * - assigned: FIRE on the DOWN edge (run the rules once), CONSUME on the UP edge so the
 *   native short action never fires.
 */
fun steeringKeyDecision(keyCode: Int, isDown: Boolean, assigned: Boolean): SteeringKeyDecision {
    if (!assigned) return SteeringKeyDecision.PASS_THROUGH
    return if (isDown) SteeringKeyDecision.FIRE else SteeringKeyDecision.CONSUME
}

/** Standard Android media track keycodes handled by the firmware before the a11y filter (#455). */
private const val MEDIA_NEXT_KEYCODE = 87
private const val MEDIA_PREVIOUS_KEYCODE = 88

/** True when the firmware switches the media track on [keyCode] before the a11y filter sees it. */
fun isFirmwareMediaTrackKey(keyCode: Int): Boolean =
    keyCode == MEDIA_NEXT_KEYCODE || keyCode == MEDIA_PREVIOUS_KEYCODE

/**
 * Pure gate for subsequent edges of a key already shown in the learn dialog (#451).
 * Swallows every edge (UP, auto-repeats, a second press) of [capturedKeyCode] so it cannot fall
 * through and trigger an existing rule while the dialog is open.
 */
fun learnCaptureSwallows(keyCode: Int, capturedKeyCode: Int?): Boolean =
    capturedKeyCode != null && keyCode == capturedKeyCode
