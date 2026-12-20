package dev.android.dynamicisland.core

import dev.android.dynamicisland.core.testing.FakeSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
    private val setting = Setting("k", 42)

    @Test
    fun getReturnsDefault() {
        val s = FakeSettings()
        assertEquals(42, s.get(setting))
    }

    @Test
    fun setAndGet() {
        val s = FakeSettings()
        s.set(setting, 7)
        assertEquals(7, s.get(setting))
    }

    @Test
    fun observeEmitsCurrentValue() = runTest {
        val s = FakeSettings()
        s.set(setting, 9)
        assertEquals(9, s.observe(setting).first())
    }

    @Test
    fun observeEmitsUpdatedValue() = runTest {
        val s = FakeSettings()
        val flow = s.observe(setting)
        s.set(setting, 5)
        assertEquals(5, flow.first())
    }

    @Test
    fun settingEquality() {
        assertEquals(Setting("k", 1), Setting("k", 1))
    }
}