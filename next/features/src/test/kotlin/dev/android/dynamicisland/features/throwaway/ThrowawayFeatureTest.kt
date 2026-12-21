package dev.android.dynamicisland.features.throwaway

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ThrowawayFeatureTest {
    @Test
    fun mirroredFolderWorks() {
        assertEquals("throwaway", ThrowawayFeature.ID)
    }
}
