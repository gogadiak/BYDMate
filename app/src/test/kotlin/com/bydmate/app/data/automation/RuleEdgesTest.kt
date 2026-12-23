package com.bydmate.app.data.automation

import com.bydmate.app.data.automation.RuleEdges.Edge.NONE
import com.bydmate.app.data.automation.RuleEdges.Edge.RISE
import com.bydmate.app.data.automation.RuleEdges.Edge.SEED
import org.junit.Assert.assertEquals
import org.junit.Test

/** A silent sensor (null) is no answer: neither its first word nor its return makes an edge. */
class RuleEdgesTest {

    private val edges = RuleEdges()

    private fun and(vararg readings: Boolean?, hash: Int = 1) = edges.onCheck(1L, hash, readings.toList(), any = false)

    private fun or(vararg readings: Boolean?) = edges.onCheck(1L, 1, readings.toList(), any = true)

    @Test fun `a condition fires when it turns true and not while it stays so`() {
        assertEquals(listOf(NONE, RISE, NONE, NONE, RISE), listOf(and(false), and(true), and(true), and(false), and(true)))
    }

    @Test fun `a condition true at the first check is only remembered`() {
        assertEquals(listOf(SEED, NONE), listOf(and(true), and(true)))
    }

    @Test fun `an edited rule starts over`() {
        and(false)
        assertEquals(SEED, and(true, hash = 2))
    }

    @Test fun `a late sensor that is already true is only remembered`() {
        assertEquals(listOf(NONE, SEED, NONE), listOf(and(null), and(true), and(true)))
        edges.retain(emptySet())
        assertEquals(listOf(NONE, SEED), listOf(and(true, null), and(true, true)))
        edges.retain(emptySet())
        assertEquals(listOf(NONE, SEED), listOf(or(null, false), or(true, false)))
    }

    @Test fun `a sensor that drops out and returns true makes no new edge`() {
        and(false)
        assertEquals(listOf(RISE, NONE, NONE), listOf(and(true), and(null), and(true)))
        edges.retain(emptySet())
        or(false, false)
        assertEquals(listOf(RISE, NONE, NONE), listOf(or(true, false), or(null, false), or(true, false)))
    }

    @Test fun `a change behind a gap is still an edge`() {
        and(false)
        assertEquals(listOf(NONE, RISE), listOf(and(null), and(true)))
    }

    @Test fun `a real turn is not lost to a sensor that has not spoken yet`() {
        and(false, null)
        assertEquals(listOf(NONE, RISE), listOf(and(true, null), and(true, true)))
    }

    @Test fun `another condition's turn under AND waits out a gap`() {
        and(false, true)
        assertEquals(listOf(NONE, RISE), listOf(and(true, null), and(true, true)))
    }

    @Test fun `a sensor this car never reports does not hold back the others under OR`() {
        assertEquals(listOf(NONE, RISE, NONE, RISE), listOf(or(null, false), or(null, true), or(null, false), or(null, true)))
    }
}
