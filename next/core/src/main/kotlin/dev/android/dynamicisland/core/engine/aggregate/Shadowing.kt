package dev.android.dynamicisland.core.engine.aggregate

import dev.android.dynamicisland.core.event.IslandEvent
import dev.android.dynamicisland.core.event.SourceId
import dev.android.dynamicisland.core.source.SourceSpec

/**
 * Resolves which sources are shadowed by others, based on [SourceSpec.supersedes].
 * A source X is shadowed when an active source Y lists X's id in its supersedes set.
 */
class Shadowing(private val specs: Map<SourceId, SourceSpec>) {
    /** Returns the set of source ids that are shadowed by the currently [active] sources. */
    fun shadowed(active: Set<SourceId>): Set<SourceId> {
        val result = linkedSetOf<SourceId>()
        for (id in active) {
            val spec = specs[id] ?: continue
            for (sup in spec.supersedes) {
                val target = sup
                if (target in active) result += target
            }
        }
        return result
    }

    /** Returns superseded ids that no source in the table declares. Must be empty. */
    fun unknownSupersedes(): Set<SourceId> {
        val unknown = linkedSetOf<SourceId>()
        for (spec in specs.values) {
            for (sup in spec.supersedes) {
                if (sup !in specs) unknown += sup
            }
        }
        return unknown
    }

    /** Filters a map of source -> events, dropping events from shadowed sources. */
    fun filter(eventsBySource: Map<SourceId, List<IslandEvent>>, active: Set<SourceId> = eventsBySource.keys): List<IslandEvent> {
        val shadowedSet = shadowed(active)
        return eventsBySource.flatMap { (id, events) ->
            if (id in shadowedSet) emptyList() else events
        }
    }
}
