package dev.android.dynamicisland.features.throwaway

import org.junit.Assert.assertEquals
import org.junit.Test

class ThrowawayFeatureTest {
    @Test
    fun mirroredFolderWorks() {
        assertEquals("throwaway", ThrowawayFeature.ID)
    }
}