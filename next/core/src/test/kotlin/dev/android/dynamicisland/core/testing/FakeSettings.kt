package dev.android.dynamicisland.core.testing

import dev.android.dynamicisland.core.settings.Setting
import dev.android.dynamicisland.core.settings.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettings : SettingsStore {
    private val values = linkedMapOf<String, Any?>()
    private val flows = linkedMapOf<String, MutableStateFlow<Any?>>()

    override fun <T> get(setting: Setting<T>): T {
        @Suppress("UNCHECKED_CAST")
        return (values[setting.key] ?: setting.default) as T
    }

    override fun <T> set(setting: Setting<T>, value: T) {
        values[setting.key] = value
        flows.getOrPut(setting.key) { MutableStateFlow<Any?>(setting.default) }.value = value
    }

    override fun <T> observe(setting: Setting<T>): Flow<T> {
        val flow = flows.getOrPut(setting.key) { MutableStateFlow<Any?>(get(setting)) }
        @Suppress("UNCHECKED_CAST")
        return flow as Flow<T>
    }
}
