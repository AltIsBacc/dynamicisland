package dev.android.dynamicisland.core.source

import dev.android.dynamicisland.core.event.IslandEvent

import kotlinx.coroutines.flow.Flow

/**
 * A source turns platform signals into a flow of events.
 * Collecting the flow is start; cancelling it is stop.
 */
interface IslandSource {
    val spec: SourceSpec
    fun events(env: SourceEnv): Flow<List<IslandEvent>>
}