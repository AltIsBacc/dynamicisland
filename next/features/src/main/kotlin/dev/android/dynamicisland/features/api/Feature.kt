package dev.android.dynamicisland.features.api

import dev.android.dynamicisland.core.source.SourceSpec

/** A feature's declaration. Its painter and settings join it in later phases. */
interface Feature {
    val source: SourceSpec
}
