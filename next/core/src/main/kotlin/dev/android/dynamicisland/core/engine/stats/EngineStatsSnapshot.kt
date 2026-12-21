package dev.android.dynamicisland.core.engine.stats

data class EngineStatsSnapshot(
    val eventsReceived: Int,
    val presentationsEmitted: Int,
    val invalidations: Int,
    val framesRequested: Int,
    val errors: Int,
)
