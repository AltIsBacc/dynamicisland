package dev.android.dynamicisland.core

/**
 * Immutable event emitted by a source. Carries the feature's own [Content].
 */
data class IslandEvent(
    val key: EventKey,
    val content: Content,
    val priority: Int = 0,
    val source: SourceId? = null,
    val transientPopup: Boolean = false,
)