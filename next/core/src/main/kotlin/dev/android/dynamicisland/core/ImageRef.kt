package dev.android.dynamicisland.core

/**
 * Reference to an image. Equality compares references (ids), never pixels.
 * Decoding happens off the main thread behind this reference.
 */
data class ImageRef(val id: String)