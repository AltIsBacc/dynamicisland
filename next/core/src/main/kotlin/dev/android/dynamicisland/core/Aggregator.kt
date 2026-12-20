@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Merges every source's flow into one list of events.
 * A source that throws emits nothing and is recorded; the others carry on.
 */
class Aggregator(
    private val sources: List<IslandSource>,
    private val env: SourceEnv,
    private val errors: ErrorCounter = ErrorCounter(),
) {
    fun events(): Flow<List<IslandEvent>> {
        if (sources.isEmpty()) return flowOf(emptyList())
        val flows = sources.map { source -> wrap(source) }
        return combine(flows) { parts -> parts.flatMap { it } }
    }

    private fun wrap(source: IslandSource): Flow<List<IslandEvent>> {
        val enabledBy = source.spec.enabledBy
        val base: Flow<List<IslandEvent>> = if (enabledBy != null) {
            env.settings.observe(enabledBy).flatMapLatest { enabled ->
                if (!enabled) flowOf(emptyList()) else source.events(env)
            }
        } else {
            source.events(env)
        }
        return base
            .distinctUntilChanged()
            .catch { errors.record(source.spec.id); emit(emptyList()) }
    }

    val errorCounter: ErrorCounter get() = errors
}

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