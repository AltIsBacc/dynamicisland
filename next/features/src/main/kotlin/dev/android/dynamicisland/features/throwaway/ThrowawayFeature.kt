package dev.android.dynamicisland.features.throwaway

import dev.android.dynamicisland.core.SourceId
import dev.android.dynamicisland.core.SourceSpec
import dev.android.dynamicisland.features.Feature

/** Marker for the throwaway feature used to prove the mirrored test layout. */
object ThrowawayFeature : Feature {
    const val ID: String = "throwaway"
    override val source: SourceSpec = SourceSpec(SourceId(ID))
}
