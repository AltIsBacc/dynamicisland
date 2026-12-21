package dev.android.dynamicisland.features.registry

import dev.android.dynamicisland.features.api.Feature
import dev.android.dynamicisland.features.throwaway.ThrowawayFeature

/**
 * Lists every feature in the module. The composition root builds the engine
 * and the painter registry from this list.
 */
object Features {
    fun all(): List<Feature> = listOf(ThrowawayFeature)
}
