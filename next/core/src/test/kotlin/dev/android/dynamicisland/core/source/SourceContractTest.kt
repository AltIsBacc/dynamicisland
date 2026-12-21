package dev.android.dynamicisland.core.source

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
import dev.android.dynamicisland.core.testing.SourceContract
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SourceContractTest {
    private class TestEnv : SourceEnv {
        override val foreground: Flow<String?> = MutableStateFlow(null)
        override val clock = FakeClock(0L)
        override val settings = FakeSettings()
    }

    private val event = IslandEvent(EventKey("k", "o"), object : Content {})
    private val setting = Setting("enabled", true)

    private class FakeSource(
        spec: SourceSpec,
        private val stream: Flow<List<IslandEvent>>,
    ) : IslandSource {
        override val spec: SourceSpec = spec
        override fun events(env: SourceEnv): Flow<List<IslandEvent>> = stream
    }

    private fun good(spec: SourceSpec = SourceSpec(SourceId("ok"))): IslandSource =
        FakeSource(spec, flow { emit(listOf(event)); awaitCancellation() })

    @Test
    fun kitRejectsSourceThatRepeatsOnEqualInput() = runTest {
        val bad = FakeSource(
            SourceSpec(SourceId("bad")),
            flow {
                repeat(3) {
                    emit(listOf(event))
                    delay(10)
                }
            },
        )
        assertFailsWith<AssertionError> { SourceContract.noEmissionOnEqualInput(bad, TestEnv()) }
    }

    @Test
    fun kitAcceptsSourceThatEmitsOnceAndWaits() = runTest {
        SourceContract.noEmissionOnEqualInput(good(), TestEnv())
    }

    @Test
    fun kitRejectsSourceThatWithholdsItsFirstEmission() = runTest {
        val bad = FakeSource(SourceSpec(SourceId("bad")), flow { awaitCancellation() })
        assertFailsWith<AssertionError> { SourceContract.firstEmissionIsNotWithheld(bad, TestEnv()) }
    }

    @Test
    fun kitAcceptsSourceThatEmitsAtOnce() = runTest {
        SourceContract.firstEmissionIsNotWithheld(good(), TestEnv())
    }

    @Test
    fun kitRejectsDisabledSourceThatStillEmits() = runTest {
        val bad = FakeSource(
            SourceSpec(SourceId("bad"), enabledBy = setting),
            flowOf(listOf(event)),
        )
        assertFailsWith<AssertionError> { SourceContract.enabledByOffEmitsNothing(bad, TestEnv()) }
    }

    @Test
    fun kitAcceptsDisabledSourceThatEmitsNothing() = runTest {
        val source = FakeSource(SourceSpec(SourceId("ok"), enabledBy = setting), flowOf(emptyList()))
        SourceContract.enabledByOffEmitsNothing(source, TestEnv())
    }

    @Test
    fun kitRejectsSourceThatThrows() = runTest {
        val bad = FakeSource(SourceSpec(SourceId("bad")), flow { throw RuntimeException("boom") })
        assertFailsWith<AssertionError> { SourceContract.errorStaysInSource(bad, TestEnv()) }
    }

    @Test
    fun kitAcceptsSourceThatStaysSilent() = runTest {
        SourceContract.errorStaysInSource(good(), TestEnv())
    }

    @Test
    fun kitRejectsSourceThatIgnoresCancellation() = runTest {
        val bad = FakeSource(
            SourceSpec(SourceId("bad")),
            flow {
                try {
                    emit(listOf(event))
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) { delay(1_000) }
                }
            },
        )
        assertFailsWith<AssertionError> { SourceContract.cancellingStopsTheWork(bad, TestEnv()) }
    }

    @Test
    fun kitAcceptsSourceThatStopsOnCancel() = runTest {
        SourceContract.cancellingStopsTheWork(good(), TestEnv())
    }
}
