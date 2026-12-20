package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/**
 * Applies an [Arbiter] to a stream of events and filters duplicate presentations.
 */
class Presenter(
    private val arbiter: Arbiter,
    private val clock: Clock,
) {
    fun arrange(
        items: List<IslandEvent>,
        hiddenByForeground: Set<EventKey> = emptySet(),
        now: Long = clock.nowMillis(),
    ): Arrangement = arbiter.arrange(items, hiddenByForeground, now)

    fun present(
        upstream: Flow<List<IslandEvent>>,
        hiddenByForeground: Flow<Set<EventKey>> = flowOf(emptySet()),
    ): Flow<Arrangement> {
        return DistinctFilter.apply(
            combine(upstream, hiddenByForeground) { events, hidden ->
                arbiter.arrange(events, hidden, clock.nowMillis())
            },
        )
    }
}