package dev.android.dynamicisland.features.throwaway

import dev.android.dynamicisland.core.event.SourceId
import dev.android.dynamicisland.core.source.SourceSpec
import dev.android.dynamicisland.features.api.Feature

/** Marker for the throwaway feature used to prove the mirrored test layout. */
object ThrowawayFeature : Feature {
    const val ID: String = "throwaway"
    override val source: SourceSpec = SourceSpec(SourceId(ID))
}
