package dev.android.dynamicisland.core

import java.util.concurrent.atomic.AtomicInteger

/**
 * Counters for efficiency assertions. All values are monotonic-ish counters
 * incremented by the engine; tests assert on them.
 */
class EngineStats {
    val eventsReceived = AtomicInteger(0)
    val presentationsEmitted = AtomicInteger(0)
    val invalidations = AtomicInteger(0)
    val framesRequested = AtomicInteger(0)
    val errors = AtomicInteger(0)

    fun snapshot(): EngineStatsSnapshot = EngineStatsSnapshot(
        eventsReceived.get(),
        presentationsEmitted.get(),
        invalidations.get(),
        framesRequested.get(),
        errors.get(),
    )
}

data class EngineStatsSnapshot(
    val eventsReceived: Int,
    val presentationsEmitted: Int,
    val invalidations: Int,
    val framesRequested: Int,
    val errors: Int,
)