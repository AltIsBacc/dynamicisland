package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.Flow

/**
 * A source turns platform signals into a flow of events.
 * Collecting the flow is start; cancelling it is stop.
 */
interface IslandSource {
    val spec: SourceSpec
    fun events(env: SourceEnv): Flow<List<IslandEvent>>
}