package dev.android.dynamicisland.core.source

import dev.android.dynamicisland.core.settings.SettingsStore
import dev.android.dynamicisland.core.time.Clock

import kotlinx.coroutines.flow.Flow

/**
 * Environment handed to a source. Holds injected platform-facing flows and
 * services; no Android Context.
 */
interface SourceEnv {
    val foreground: Flow<String?>
    val clock: Clock
    val settings: SettingsStore
}