package dev.android.dynamicisland.core.engine.aggregate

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
import kotlin.test.assertTrue

class ShadowingTest {
    private val a = SourceId("a")
    private val b = SourceId("b")

    private fun table() = mapOf(
        a to SourceSpec(a, supersedes = setOf(b)),
        b to SourceSpec(b),
    )

    @Test
    fun supersededSourceShadowed() {
        val sh = Shadowing(table())
        assertEquals(setOf(b), sh.shadowed(setOf(a, b)))
    }

    @Test
    fun inactiveSupersederDoesNotShadow() {
        val sh = Shadowing(table())
        assertEquals(emptySet(), sh.shadowed(setOf(b)))
    }

    @Test
    fun filterDropsShadowedEvents() {
        val sh = Shadowing(table())
        val ev = IslandEvent(EventKey("k", "o"), object : Content {})
        val out = sh.filter(mapOf(a to listOf(ev), b to listOf(ev)), setOf(a, b))
        assertEquals(1, out.size)
    }

    @Test
    fun knownSupersedesIdsAreAccepted() {
        assertTrue(Shadowing(table()).unknownSupersedes().isEmpty())
    }

    @Test
    fun unknownSupersedesIdIsReported() {
        val missing = SourceId("missing")
        val specs = mapOf(a to SourceSpec(a, supersedes = setOf(missing, b)), b to SourceSpec(b))
        assertEquals(setOf(missing), Shadowing(specs).unknownSupersedes())
    }
}
