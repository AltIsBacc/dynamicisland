package dev.android.dynamicisland.core.engine.arbiter

import dev.android.dynamicisland.core.event.IslandEvent
import dev.android.dynamicisland.core.engine.arbiter.Hint

/** Outcome of [Arbiter.arrange]. */
data class Arrangement(
    val shown: List<IslandEvent>,
    val bubbled: List<IslandEvent>,
    val hint: Int = Hint.NONE,
    val flyIn: Boolean = false,
    val nextDeferredAt: Long = Long.MAX_VALUE,
)
