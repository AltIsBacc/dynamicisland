package dev.android.dynamicisland.core.settings

import dev.android.dynamicisland.core.engine.aggregate.*
import dev.android.dynamicisland.core.engine.arbiter.*
import dev.android.dynamicisland.core.engine.present.*
import dev.android.dynamicisland.core.engine.stats.*
import dev.android.dynamicisland.core.event.*
import dev.android.dynamicisland.core.settings.*
import dev.android.dynamicisland.core.source.*
import dev.android.dynamicisland.core.time.*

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