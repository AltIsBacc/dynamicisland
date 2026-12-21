package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.engine.arbiter.Arbiter
import dev.android.dynamicisland.core.engine.arbiter.Arrangement
import dev.android.dynamicisland.core.engine.arbiter.Hint
import dev.android.dynamicisland.core.engine.stats.EngineStats
import dev.android.dynamicisland.core.event.EventKey
import dev.android.dynamicisland.core.event.IslandEvent
import dev.android.dynamicisland.core.time.Clock

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach

/**
 * Applies an [Arbiter] to a stream of events and filters duplicate presentations.
 */
class Presenter(
    private val arbiter: Arbiter,
    private val clock: Clock,
    private val stats: EngineStats = EngineStats(),
) {
    fun arrange(
        items: List<IslandEvent>,
        hiddenByForeground: Set<EventKey> = emptySet(),
        now: Long = clock.nowMillis(),
    ): Arrangement = arbiter.arrange(items, hiddenByForeground, now)

    fun present(
        upstream: Flow<List<IslandEvent>>,
        hiddenByForeground: Flow<Set<EventKey>> = flowOf(emptySet()),
    ): Flow<Presentation> {
        return DistinctFilter.apply(
            combine(upstream, hiddenByForeground) { events, hidden ->
                toPresentation(arbiter.arrange(events, hidden, clock.nowMillis()))
            },
        ).onEach {
            stats.presentationsEmitted.incrementAndGet()
            // Each presentation that reaches the views asks for one redraw.
            stats.invalidations.incrementAndGet()
        }
    }

    private fun toPresentation(arrangement: Arrangement): Presentation = Presentation(
        pill = PillModel(primary = arrangement.shown.firstOrNull(), count = arrangement.shown.size),
        bubble = BubbleModel(items = arrangement.bubbled),
        cards = CardModel(cards = arrangement.shown),
        hint = arrangement.hint,
        flyIn = arrangement.flyIn,
    )

    val engineStats: EngineStats get() = stats
}
