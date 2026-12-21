package dev.android.dynamicisland.core.event

/**
 * Reference to an image. Equality compares references (ids), never pixels.
 * Decoding happens off the main thread behind this reference.
 */
data class ImageRef(val id: String)