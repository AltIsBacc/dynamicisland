package dev.android.dynamicisland.core.engine.aggregate

import dev.android.dynamicisland.core.engine.aggregate.*
import dev.android.dynamicisland.core.engine.arbiter.*
import dev.android.dynamicisland.core.engine.present.*
import dev.android.dynamicisland.core.engine.stats.*
import dev.android.dynamicisland.core.event.*
import dev.android.dynamicisland.core.settings.*
import dev.android.dynamicisland.core.source.*
import dev.android.dynamicisland.core.time.*

import dev.android.dynamicisland.core.testing.FakeClock
import dev.android.dynamicisland.core.testing.FakeSettings
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AggregatorTest {
    private class TestEnv : SourceEnv {
        override val foreground: Flow<String?> = MutableStateFlow(null)
        override val clock = FakeClock(0L)
        override val settings = FakeSettings()
    }

    private class FakeSource(
        override val spec: SourceSpec,
        private val stream: Flow<List<IslandEvent>>,
    ) : IslandSource {
        override fun events(env: SourceEnv): Flow<List<IslandEvent>> = stream
    }

    private val event = IslandEvent(EventKey("k", "o"), object : Content {})

    @Test
    fun silentSourceDoesNotHoldBackOthers() = runTest {
        val live = FakeSource(SourceSpec(SourceId("live")), flowOf(listOf(event)))
        val silent = FakeSource(SourceSpec(SourceId("silent")), flow { awaitCancellation() })
        val agg = Aggregator(listOf(live, silent), TestEnv())

        val merged = agg.events().first { it.isNotEmpty() }

        assertEquals(listOf(event.copy(source = SourceId("live"))), merged)
        assertEquals(1, agg.engineStats.eventsReceived.get())
        assertEquals(0, agg.engineStats.errors.get())
    }

    @Test
    fun errorInOneSourceDoesNotStopOthers() = runTest {
        val later = IslandEvent(EventKey("k2", "o"), object : Content {})
        val liveEvents = MutableSharedFlow<List<IslandEvent>>(extraBufferCapacity = 1)
        val broken = FakeSource(SourceSpec(SourceId("broken")), flow { throw RuntimeException("boom") })
        val live = FakeSource(SourceSpec(SourceId("live")), liveEvents)
        val agg = Aggregator(listOf(broken, live), TestEnv())

        val received = async { agg.events().filter { it.isNotEmpty() }.take(2).toList() }
        // The live source stays quiet until the broken source has failed.
        while (agg.errorCounter.count(SourceId("broken")) == 0) yield()
        assertEquals(1, agg.engineStats.errors.get())

        // Both events sent after the error must still reach the merged flow.
        liveEvents.emit(listOf(event))
        liveEvents.emit(listOf(later))

        val tagged = event.copy(source = SourceId("live"))
        val taggedLater = later.copy(source = SourceId("live"))
        assertEquals(listOf(listOf(tagged), listOf(taggedLater)), received.await())
        assertEquals(1, agg.errorCounter.count(SourceId("broken")))
        assertEquals(1, agg.engineStats.errors.get())
        assertEquals(2, agg.engineStats.eventsReceived.get())
    }

    @Test
    fun disabledSourceEmitsNothing() = runTest {
        val setting = Setting("enabled", true)
        val source = FakeSource(SourceSpec(SourceId("s"), enabledBy = setting), flowOf(listOf(event)))
        val env = TestEnv()
        env.settings.set(setting, false)
        val agg = Aggregator(listOf(source), env)

        val out = agg.events().take(1).toList()

        assertTrue(out.all { it.isEmpty() })
        assertEquals(0, agg.engineStats.eventsReceived.get())
    }

    @Test
    fun supersededSourceIsShadowed() = runTest {
        val a = FakeSource(SourceSpec(SourceId("a"), supersedes = setOf(SourceId("b"))), flowOf(listOf(event)))
        val b = FakeSource(SourceSpec(SourceId("b")), flowOf(listOf(event.copy(source = SourceId("b")))))
        val agg = Aggregator(listOf(a, b), TestEnv())

        val merged = agg.events().first { it.isNotEmpty() }

        assertEquals(1, merged.size)
        assertEquals(SourceId("a"), merged.first().source)
        assertEquals(1, agg.engineStats.eventsReceived.get())
        assertEquals(0, agg.engineStats.errors.get())
    }
}
