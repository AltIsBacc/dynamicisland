package dev.android.dynamicisland.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArbiterTest {
    private fun ev(key: String, priority: Int = 0, popup: Boolean = false): IslandEvent =
        IslandEvent(EventKey(key, "o"), object : Content {}, priority, transientPopup = popup)

    @Test
    fun flyInDelayDefersReturningItem() {
        val arb = Arbiter(flyInDelayMs = 260)
        val e = ev("a")
        // refresh 1: item hidden by foreground app
        arb.arrange(emptyList(), hiddenByForeground = setOf(e.key), now = 0)
        // refresh 2: foreground gone, item returns -> deferred
        val r2 = arb.arrange(listOf(e), hiddenByForeground = emptySet(), now = 10)
        assertEquals(0, r2.shown.size)
        assertEquals(10 + 260, r2.nextDeferredAt)
        // refresh 3: after delay, flies in
        val r3 = arb.arrange(listOf(e), hiddenByForeground = emptySet(), now = 10 + 260)
        assertEquals(1, r3.shown.size)
        assertEquals(Long.MAX_VALUE, r3.nextDeferredAt)
    }

    @Test
    fun minimizeAndRestore() {
        val arb = Arbiter()
        val e = ev("a")
        assertTrue(arb.minimize(e))
        assertFalse(arb.minimize(e))
        assertTrue(arb.hasMinimized())
        assertTrue(arb.restore(now = 100))
        assertFalse(arb.hasMinimized())
    }

    @Test
    fun cycleRequiresTwo() {
        val arb = Arbiter()
        val a = ev("a")
        val b = ev("b")
        assertFalse(arb.cycle(1)) // no prior arrange -> cycleOrder empty
        arb.arrange(listOf(a, b), now = 0)
        assertTrue(arb.cycle(1))
    }

    @Test
    fun arrangementShownContainsEvents() {
        val arb = Arbiter()
        val a = ev("a")
        val r = arb.arrange(listOf(a), now = 0)
        assertEquals(1, r.shown.size)
    }
}