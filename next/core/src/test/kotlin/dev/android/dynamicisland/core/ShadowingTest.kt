package dev.android.dynamicisland.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShadowingTest {
    private val a = SourceId("a")
    private val b = SourceId("b")

    @Test
    fun supersededSourceShadowed() {
        val specs = mapOf(
            a to SourceSpec(a, supersedes = setOf("b")),
            b to SourceSpec(b),
        )
        val sh = Shadowing(specs)
        assertEquals(setOf(b), sh.shadowed(setOf(a, b)))
    }

    @Test
    fun inactiveSupersederDoesNotShadow() {
        val specs = mapOf(
            a to SourceSpec(a, supersedes = setOf("b")),
            b to SourceSpec(b),
        )
        val sh = Shadowing(specs)
        assertEquals(emptySet(), sh.shadowed(setOf(b)))
    }

    @Test
    fun filterDropsShadowedEvents() {
        val specs = mapOf(
            a to SourceSpec(a, supersedes = setOf("b")),
            b to SourceSpec(b),
        )
        val sh = Shadowing(specs)
        val ev = IslandEvent(EventKey("k", "o"), object : Content {})
        val out = sh.filter(mapOf(a to listOf(ev), b to listOf(ev)), setOf(a, b))
        assertEquals(1, out.size)
    }
}