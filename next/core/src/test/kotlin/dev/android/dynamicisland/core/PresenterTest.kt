package dev.android.dynamicisland.core

import dev.android.dynamicisland.core.fakes.FakeClock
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
        val presenter = Presenter(arb, clock)
        val e = IslandEvent(EventKey("a", "o"), object : Content {})
        val flow = presenter.present(flowOf(listOf(e), listOf(e)))
        val out = flow.toList(mutableListOf())
        assertEquals(1, out.size)
    }
}