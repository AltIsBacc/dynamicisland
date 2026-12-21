package dev.android.dynamicisland.core.event

import dev.android.dynamicisland.core.engine.aggregate.*
import dev.android.dynamicisland.core.engine.arbiter.*
import dev.android.dynamicisland.core.engine.present.*
import dev.android.dynamicisland.core.engine.stats.*
import dev.android.dynamicisland.core.event.*
import dev.android.dynamicisland.core.settings.*
import dev.android.dynamicisland.core.source.*
import dev.android.dynamicisland.core.time.*

import dev.android.dynamicisland.core.testing.FakeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EventModelTest {
    @Test
    fun eventKeyEquality() {
        assertEquals(EventKey("call", "a"), EventKey("call", "a"))
        assertNotEquals(EventKey("call", "a"), EventKey("call", "b"))
    }

    @Test
    fun imageRefEqualityByReference() {
        assertEquals(ImageRef("x"), ImageRef("x"))
    }

    @Test
    fun islandEventEquality() {
        val c = object : Content {}
        val a = IslandEvent(EventKey("k", "o"), c, 1)
        val b = IslandEvent(EventKey("k", "o"), c, 1)
        assertEquals(a, b)
    }

    @Test
    fun fakeClockAdvances() {
        val clock = FakeClock(10L)
        assertEquals(10L, clock.nowMillis())
        clock.advanceBy(5L)
        assertEquals(15L, clock.nowMillis())
    }
}