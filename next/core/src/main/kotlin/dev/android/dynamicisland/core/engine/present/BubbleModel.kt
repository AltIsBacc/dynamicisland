package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.event.IslandEvent

/** Value model for the side bubble holding minimized items. */
data class BubbleModel(val items: List<IslandEvent> = emptyList())
