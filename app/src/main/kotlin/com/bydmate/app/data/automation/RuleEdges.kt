package com.bydmate.app.data.automation

import java.util.concurrent.ConcurrentHashMap

/**
 * Edge detection of the rules: a rule fires when its condition turns true, not while it stays so.
 * An edited rule (another hash) starts over instead of being compared with the old one's state,
 * which fired rules right at save time (#51).
 *
 * A silent sensor is no answer (AndyShaman 5.2.0): a condition found true when its sensor first
 * speaks is remembered, not fired, and a value that comes back after a gap is no new edge.
 */
internal class RuleEdges {

    /** [SEED]: true when first seen, so only remembered. */
    enum class Edge { RISE, SEED, NONE }

    /** [answers]: each trigger's last reading, null if it never had one. [matched]: null until it is known. */
    private class State(val triggersHash: Int, val answers: List<Boolean?>, val matched: Boolean?)

    private val states = ConcurrentHashMap<Long, State>()

    fun retain(activeIds: Set<Long>) {
        states.keys.retainAll(activeIds)
    }

    /** One check of a rule: [readings] of its triggers (null = the sensor is silent), joined by OR if [any], else AND. */
    fun onCheck(ruleId: Long, triggersHash: Int, readings: List<Boolean?>, any: Boolean): Edge {
        val last = states[ruleId]?.takeIf { it.triggersHash == triggersHash }
        val answers = readings.mapIndexed { i, now -> now ?: last?.answers?.get(i) }
        val matches = if (any) readings.any { it == true } else readings.all { it == true }
        val refuted = if (any) answers.none { it == true } else answers.any { it == false }
        val matched = when {
            matches -> true
            refuted -> false
            else -> last?.matched // a silent sensor keeps what was known, never makes a match
        }
        states[ruleId] = State(triggersHash, answers, matched)
        val heardBefore = readings.indices.any { readings[it] == true && last?.answers?.get(it) != null }
        return when {
            !matches || last?.matched == true -> Edge.NONE
            last?.matched == false && heardBefore -> Edge.RISE
            else -> Edge.SEED
        }
    }
}
