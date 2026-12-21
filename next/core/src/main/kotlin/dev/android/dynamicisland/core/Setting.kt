package dev.android.dynamicisland.core

/**
 * A typed setting key with a default value.
 */
data class Setting<T>(val key: String, val default: T)