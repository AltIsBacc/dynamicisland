package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.engine.aggregate.*
import dev.android.dynamicisland.core.engine.arbiter.*
import dev.android.dynamicisland.core.engine.present.*
import dev.android.dynamicisland.core.engine.stats.*
import dev.android.dynamicisland.core.event.*
import dev.android.dynamicisland.core.settings.*
import dev.android.dynamicisland.core.source.*
import dev.android.dynamicisland.core.time.*

import dev.android.dynamicisland.core.testing.FakeClock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PresenterTest {
    private fun event(key: String) = IslandEvent(EventKey(key, "o"), object : Content {})

    @Test
    fun distinctFilterSuppressesDuplicateArrangement() = runTest {
        val clock = FakeClock(0L)
        val arb = Arbiter()
        val stats = EngineStats()
        val presenter = Presenter(arb, clock, stats)
        val e = event("a")
        val flow = presenter.present(flowOf(listOf(e), listOf(e)))
        val out = flow.toList(mutableListOf())
        assertEquals(1, out.size)
        assertEquals(1, stats.presentationsEmitted.get())
        assertEquals(1, stats.invalidations.get())
        assertEquals(0, stats.errors.get())
    }

    @Test
    fun thousandIdenticalPostsEmitOnePresentation() = runTest {
        val clock = FakeClock(0L)
        val arb = Arbiter()
        val stats = EngineStats()
        val presenter = Presenter(arb, clock, stats)
        val e = event("a")
        val repeated = List(1_000) { listOf(e) }
        val out = presenter.present(flowOf(*repeated.toTypedArray())).toList(mutableListOf())
        assertEquals(1, out.size)
        assertEquals(1, stats.presentationsEmitted.get())
        assertEquals(1, stats.invalidations.get())
        assertEquals(0, stats.framesRequested.get())
    }

    @Test
    fun changedStateIsPresentedAgain() = runTest {
        val stats = EngineStats()
        val presenter = Presenter(Arbiter(), FakeClock(0L), stats)
        val a = event("a")
        val b = event("b")
        val out = presenter.present(flowOf(listOf(a), listOf(a, b))).toList(mutableListOf())
        assertEquals(2, out.size)
        assertEquals(2, stats.presentationsEmitted.get())
        assertEquals(2, stats.invalidations.get())
    }
}
