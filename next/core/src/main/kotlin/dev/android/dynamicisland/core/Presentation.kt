package dev.android.dynamicisland.core

/** Value model for the pill at the top of the screen. */
data class PillModel(val primary: IslandEvent? = null, val count: Int = 0)

/** Value model for the side bubble holding minimized items. */
data class BubbleModel(val items: List<IslandEvent> = emptyList())

/** Value model for the stack of cards. */
data class CardModel(val cards: List<IslandEvent> = emptyList())

/**
 * Immutable output of the Presenter. Equal presentations are never re-drawn.
 */
data class Presentation(
    val pill: PillModel = PillModel(),
    val bubble: BubbleModel = BubbleModel(),
    val cards: CardModel = CardModel(),
    val hint: Int = Hint.NONE,
    val flyIn: Boolean = false,
)
