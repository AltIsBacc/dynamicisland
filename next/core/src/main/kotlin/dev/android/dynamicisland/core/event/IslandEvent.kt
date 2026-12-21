package dev.android.dynamicisland.core.event

/**
 * Immutable event emitted by a source. Carries the feature's own [Content].
 *
 * [popupTier] orders popups above everything else and is never crossed by a boost:
 * 0 = not a popup, 1 = other popups, 2 = system events and incoming calls, 3 = charging.
 * [postTime] is the time the source posted the event; newer wins ties.
 */
data class IslandEvent(
    val key: EventKey,
    val content: Content,
    val priority: Int = 0,
    val source: SourceId? = null,
    val transientPopup: Boolean = false,
    val popupTier: Int = 0,
    val postTime: Long = 0L,
)
