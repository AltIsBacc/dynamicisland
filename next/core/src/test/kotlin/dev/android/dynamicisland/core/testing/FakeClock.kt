package dev.android.dynamicisland.core.testing

import dev.android.dynamicisland.core.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeClock(startMillis: Long = 0L) : Clock {
    private val state = MutableStateFlow(startMillis)
    val flow: StateFlow<Long> = state
    override fun nowMillis(): Long = state.value
    fun advanceBy(ms: Long) { state.value += ms }
    fun set(ms: Long) { state.value = ms }
}
