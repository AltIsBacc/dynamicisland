package dev.android.dynamicisland.host

import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class SmokeTest {
    @Test
    fun hookEntryInstantiates() {
        assertNotNull(HookEntry())
    }
}
