package dev.android.dynamicisland.core.engine.present

import dev.android.dynamicisland.core.engine.arbiter.Hint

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
