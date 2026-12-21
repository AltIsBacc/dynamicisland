package dev.android.dynamicisland.core.engine.aggregate

import dev.android.dynamicisland.core.event.SourceId

/**
 * Counts per-source errors for diagnostics.
 */
class ErrorCounter {
    private val counts = linkedMapOf<SourceId, Int>()
    @Synchronized
    fun record(id: SourceId) { counts[id] = (counts[id] ?: 0) + 1 }
    @Synchronized
    fun count(id: SourceId): Int = counts[id] ?: 0
    @Synchronized
    fun all(): Map<SourceId, Int> = counts.toMap()
}
