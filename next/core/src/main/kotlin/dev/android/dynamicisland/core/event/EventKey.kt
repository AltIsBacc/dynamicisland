package dev.android.dynamicisland.core.event

/**
 * Typed key for an event. Replaces the string-prefix matching used previously.
 */
data class EventKey(val kind: String, val origin: String)