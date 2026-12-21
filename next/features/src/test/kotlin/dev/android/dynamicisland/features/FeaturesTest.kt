package dev.android.dynamicisland.features

import dev.android.dynamicisland.core.Shadowing
import dev.android.dynamicisland.core.SourceId
import dev.android.dynamicisland.core.SourceSpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FeaturesTest {
    private fun unknownSupersedes(features: List<Feature>): Set<SourceId> =
        Shadowing(features.associate { it.source.id to it.source }).unknownSupersedes()

    @Test
    fun everySupersededIdExistsInFeatures() {
        assertTrue(unknownSupersedes(Features.all()).isEmpty())
    }

    @Test
    fun unknownSupersedesIdFailsTheCheck() {
        val missing = SourceId("missing")
        val fake = object : Feature {
            override val source = SourceSpec(SourceId("a"), supersedes = setOf(missing))
        }
        assertEquals(setOf(missing), unknownSupersedes(listOf(fake)))
    }
}
