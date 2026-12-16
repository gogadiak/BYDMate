package com.bydmate.app.data.autoservice

import org.junit.Assert.assertEquals
import org.junit.Test

class RisingEdgeTest {

    @Test
    fun `one rise per network however often it repeats`() {
        val edge = RisingEdge<String>()

        assertEquals(listOf(true, false, false), List(3) { edge.rose("wlan", true) })
    }

    @Test
    fun `going down and up again is a new rise`() {
        val edge = RisingEdge<String>()

        assertEquals(listOf(true, false, true), listOf(edge.rose("wlan", true), edge.rose("wlan", false), edge.rose("wlan", true)))
    }

    @Test
    fun `a lost network rises again, another network rises on its own`() {
        val edge = RisingEdge<String>()
        edge.rose("a", true)

        edge.lost("a")

        assertEquals(listOf(true, true), listOf(edge.rose("a", true), edge.rose("b", true)))
    }
}
