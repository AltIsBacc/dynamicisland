package dev.android.dynamicisland.core.engine.arbiter

import dev.android.dynamicisland.core.engine.aggregate.*
import dev.android.dynamicisland.core.engine.arbiter.*
import dev.android.dynamicisland.core.engine.present.*
import dev.android.dynamicisland.core.engine.stats.*
import dev.android.dynamicisland.core.event.*
import dev.android.dynamicisland.core.settings.*
import dev.android.dynamicisland.core.source.*
import dev.android.dynamicisland.core.time.*

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArbiterTest {
    private fun ev(
        key: String,
        priority: Int = 60,
        popup: Boolean = false,
        tier: Int = if (popup) 1 else 0,
        posted: Long = 0,
    ): IslandEvent = IslandEvent(
        EventKey(key, "o"),
        object : Content {},
        priority,
        transientPopup = popup,
        popupTier = tier,
        postTime = posted,
    )

    private fun popup(key: String, posted: Long, tier: Int = 2, priority: Int = 65): IslandEvent =
        ev(key, priority = priority, popup = true, tier = tier, posted = posted)

    private fun keys(items: List<IslandEvent>): List<String> = items.map { it.key.kind }

    private val none = emptySet<EventKey>()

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
        assertTrue(arb.restore(100))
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

    // Characterization tests ported from the old ItemLedgerTest.

    @Test
    fun ordersByPriorityThenNewest() {
        val arb = Arbiter()
        val a = arb.arrange(
            listOf(
                ev("old", priority = 60, posted = 1),
                ev("call", priority = 100, posted = 0),
                ev("new", priority = 60, posted = 2),
            ),
            none,
            1000,
        )
        assertEquals(listOf("call", "new", "old"), keys(a.shown))
    }

    @Test
    fun minimizeMovesItemToBubbleAndRestoreBringsItFirst() {
        val arb = Arbiter()
        val x = ev("x", priority = 60, posted = 1)
        val y = ev("y", priority = 60, posted = 2)
        arb.arrange(listOf(x, y), none, 1000)
        assertTrue(arb.minimize(y))
        assertFalse(arb.minimize(y))
        var a = arb.arrange(listOf(x, y), none, 1100)
        assertEquals(listOf("x"), keys(a.shown))
        assertEquals(listOf("y"), keys(a.bubbled))
        assertEquals(Hint.TO_LEFT, a.hint)
        assertTrue(arb.restore(1200))
        a = arb.arrange(listOf(x, y), none, 1200)
        assertEquals("y", a.shown.first().key.kind)
        assertFalse(arb.hasMinimized())
    }

    @Test
    fun aPopupComesBeforeEverythingElseIncludingACall() {
        val arb = Arbiter()
        val a = arb.arrange(
            listOf(
                ev("match", priority = 60, posted = 1),
                ev("call", priority = 100, posted = 0),
                ev("rec", priority = 80, posted = 2),
                popup("charging", 3),
            ),
            none,
            1000,
        )
        assertEquals(listOf("charging", "call", "rec", "match"), keys(a.shown))
    }

    @Test
    fun chargingThenSystemPopupsOutrankNewerNotificationPeeksAndBoosts() {
        val arb = Arbiter()
        val charging = popup("event:charging", 1, tier = 3)
        val system = popup("event:toggle:dnd", 2, tier = 2)
        val peek = popup("peek:message", 3, tier = 1, priority = 95)
        val call = ev("call", priority = 100, posted = 4)
        val items = listOf(call, peek, system, charging)
        arb.arrange(items, none, 1000)
        arb.minimize(peek)
        arb.restore(1050) // Even an explicit boost does not put a message above short system feedback.
        assertEquals(
            listOf("event:charging", "event:toggle:dnd", "peek:message", "call"),
            keys(arb.arrange(items, none, 1100).shown),
        )
        assertEquals(
            listOf("event:toggle:dnd", "peek:message", "call"),
            keys(arb.arrange(listOf(call, peek, system), none, 1200).shown),
        )
    }

    @Test
    fun thePopupGoesAndTheOthersComeBackInTheirOrder() {
        val arb = Arbiter()
        val match = ev("match", priority = 60, posted = 1)
        val rec = ev("rec", priority = 80, posted = 2)
        assertEquals(listOf("rec", "match"), keys(arb.arrange(listOf(match, rec), none, 1000).shown))
        assertEquals(
            listOf("dnd", "rec", "match"),
            keys(arb.arrange(listOf(match, rec, popup("dnd", 5)), none, 1100).shown),
        )
        assertEquals(listOf("rec", "match"), keys(arb.arrange(listOf(match, rec), none, 5200).shown))
    }

    @Test
    fun aBoostedItemDoesNotKeepAPopupDown() {
        val arb = Arbiter()
        val match = ev("match", priority = 60, posted = 1)
        val hidden = setOf(match.key)
        arb.arrange(emptyList(), hidden, 1000) // the app on screen hid it
        arb.arrange(listOf(match), none, 1100) // the app left: it flies in, boosted
        val a = arb.arrange(listOf(match, popup("charging", 2000)), none, 2000)
        assertEquals("charging", a.shown.first().key.kind)
    }

    @Test
    fun whatTheUserSwipedToIsKeptThroughAPopupAndComesBack() {
        val arb = Arbiter()
        val a = ev("a", priority = 60, posted = 3)
        val b = ev("b", priority = 60, posted = 2)
        val c = ev("c", priority = 60, posted = 1)
        arb.arrange(listOf(a, b, c), none, 1000)
        assertTrue(arb.cycle(1))
        assertEquals(listOf("b", "c", "a"), keys(arb.arrange(listOf(a, b, c), none, 1100).shown))
        assertEquals(
            listOf("p", "b", "c", "a"),
            keys(arb.arrange(listOf(a, b, c, popup("p", 2)), none, 1200).shown),
        )
        assertEquals(listOf("b", "c", "a"), keys(arb.arrange(listOf(a, b, c), none, 6000).shown))
    }

    @Test
    fun cyclingIgnoresThePopupThatIsOnTop() {
        val arb = Arbiter()
        val a = ev("a", priority = 60, posted = 2)
        val b = ev("b", priority = 60, posted = 1)
        arb.arrange(listOf(a, b, popup("p", 3)), none, 1000)
        assertTrue(arb.cycle(1))
        assertEquals(
            listOf("p", "b", "a"),
            keys(arb.arrange(listOf(a, b, popup("p", 3)), none, 1100).shown),
        )
        val alone = Arbiter()
        alone.arrange(listOf(ev("only", priority = 60, posted = 1), popup("p", 2)), none, 1000)
        assertFalse(alone.cycle(1))
    }
}
