package com.bydmate.app.data.autoservice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class A11yListRewriteTest {

    private val ours = "com.bydmate.app/.cluster.SteeringWheelKeyService"
    private val other = "com.other/.Reader"

    @Test
    fun `our component already listed is rebound, the others kept`() {
        val rewrite = A11yListRewrite.of("$other:com.bydmate.app/com.bydmate.app.cluster.SteeringWheelKeyService", true, ours)

        assertEquals(A11yListRewrite(listOf(other), listed = true), rewrite)
    }

    @Test
    fun `not listed after a cold boot is appended, no removal pause`() {
        assertEquals(A11yListRewrite(listOf(other), listed = false), A11yListRewrite.of(other, true, ours))
    }

    @Test
    fun `an unset list with no service running is empty`() {
        assertEquals(A11yListRewrite(emptyList(), listed = false), A11yListRewrite.of(null, false, ours))
    }

    @Test
    fun `an unreadable list while services run writes nothing`() {
        assertNull(A11yListRewrite.of(null, true, ours))
    }
}
