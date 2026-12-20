package dev.android.dynamicisland.core

import dev.android.dynamicisland.core.testing.FakeClock
import dev.android.dynamicisland.core.testing.FakeSettings
import dev.android.dynamicisland.core.testing.SourceContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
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

    private class AlwaysEmits(private val event: IslandEvent, spec: SourceSpec) : IslandSource {
        override val spec: SourceSpec = spec
        override fun events(env: SourceEnv): Flow<List<IslandEvent>> = flowOf(listOf(event))
    }

    @Test
    fun kitRejectsSourceThatRepeatsOnEqualInput() = runTest {
        val source = AlwaysEmits(event, SourceSpec(SourceId("bad")))
        assertFailsWith<AssertionError> {
            SourceContract.noEmissionOnEqualInput(source, TestEnv())
        }
    }

    @Test
    fun kitRejectsDisabledSourceThatStillEmits() = runTest {
        val source = AlwaysEmits(event, SourceSpec(SourceId("bad"), enabledBy = setting))
        assertFailsWith<AssertionError> {
            SourceContract.enabledByOffEmitsNothing(source, TestEnv())
        }
    }
}
