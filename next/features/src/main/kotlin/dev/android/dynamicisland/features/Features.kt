package dev.android.dynamicisland.features

import dev.android.dynamicisland.core.SourceSpec
import dev.android.dynamicisland.features.throwaway.ThrowawayFeature

/** A feature's declaration. Its painter and settings join it in later phases. */
interface Feature {
    val source: SourceSpec
}

/**
 * Lists every feature in the module. The composition root builds the engine
 * and the painter registry from this list.
 */
object Features {
    fun all(): List<Feature> = listOf(ThrowawayFeature)
}
