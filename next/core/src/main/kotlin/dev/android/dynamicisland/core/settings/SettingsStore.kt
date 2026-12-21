package dev.android.dynamicisland.core.settings

import kotlinx.coroutines.flow.Flow

/**
 * Store for settings. Injected; no statics.
 */
interface SettingsStore {
    fun <T> get(setting: Setting<T>): T
    fun <T> set(setting: Setting<T>, value: T)
    fun <T> observe(setting: Setting<T>): Flow<T>
}