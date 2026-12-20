package dev.android.dynamicisland.host

import org.junit.Assert.assertNotNull
import org.junit.Test

class SmokeTest {
    @Test
    fun hookEntryInstantiates() {
        assertNotNull(HookEntry())
    }
}