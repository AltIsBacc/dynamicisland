package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.event.IslandEvent

/** Value model for the stack of cards. */
data class CardModel(val cards: List<IslandEvent> = emptyList())
