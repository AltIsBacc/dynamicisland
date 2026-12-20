package dev.android.dynamicisland.core

import dev.android.dynamicisland.core.testing.FakeClock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PresenterTest {
    @Test
    fun distinctFilterSuppressesDuplicateArrangement() = runTest {
        val clock = FakeClock(0L)
        val arb = Arbiter()
        val stats = EngineStats()
        val presenter = Presenter(arb, clock, stats)
        val e = IslandEvent(EventKey("a", "o"), object : Content {})
        val flow = presenter.present(flowOf(listOf(e), listOf(e)))
        val out = flow.toList(mutableListOf())
        assertEquals(1, out.size)
        assertEquals(1, stats.presentationsEmitted.get())
    }

    @Test
    fun thousandIdenticalPostsEmitOnePresentation() = runTest {
        val clock = FakeClock(0L)
        val arb = Arbiter()
        val stats = EngineStats()
        val presenter = Presenter(arb, clock, stats)
        val e = IslandEvent(EventKey("a", "o"), object : Content {})
        val repeated = List(1_000) { listOf(e) }
        val out = presenter.present(flowOf(*repeated.toTypedArray())).toList(mutableListOf())
        assertEquals(1, out.size)
        assertEquals(1, stats.presentationsEmitted.get())
    }
}
