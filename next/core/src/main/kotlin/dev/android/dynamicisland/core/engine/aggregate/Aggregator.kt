@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.android.dynamicisland.core.engine.aggregate

import dev.android.dynamicisland.core.engine.stats.EngineStats
import dev.android.dynamicisland.core.event.IslandEvent
import dev.android.dynamicisland.core.event.SourceId
import dev.android.dynamicisland.core.source.IslandSource
import dev.android.dynamicisland.core.source.SourceEnv
import dev.android.dynamicisland.core.source.SourceSpec

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

/**
 * Merges every source's flow into one list of events.
 * A source that throws emits nothing and is recorded; the others carry on.
 * Sources listed in another active source's [SourceSpec.supersedes] are shadowed.
 */
class Aggregator(
    private val sources: List<IslandSource>,
    private val env: SourceEnv,
    private val errors: ErrorCounter = ErrorCounter(),
    private val shadowing: Shadowing = Shadowing(sources.associate { it.spec.id to it.spec }),
    private val stats: EngineStats = EngineStats(),
) {
    fun events(): Flow<List<IslandEvent>> {
        if (sources.isEmpty()) return flowOf(emptyList())
        val flows = sources.map { source -> wrap(source) }
        return combine(flows) { parts ->
            val active = linkedSetOf<SourceId>()
            val tagged = sources.mapIndexed { i, source ->
                val events = parts[i].map { it.copy(source = it.source ?: source.spec.id) }
                if (events.isNotEmpty()) active += source.spec.id
                source.spec.id to events
            }
            val shadowed = shadowing.shadowed(active)
            val merged = tagged.flatMap { (id, events) ->
                if (id in shadowed) emptyList() else events
            }
            stats.eventsReceived.addAndGet(merged.size)
            merged
        }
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
            .onStart { emit(emptyList<IslandEvent>()) }
            .catch {
                errors.record(source.spec.id)
                stats.errors.incrementAndGet()
                emit(emptyList())
            }
    }

    val errorCounter: ErrorCounter get() = errors
    val engineStats: EngineStats get() = stats
}


