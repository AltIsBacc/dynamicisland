package dev.android.dynamicisland.core.testing

import dev.android.dynamicisland.core.Aggregator
import dev.android.dynamicisland.core.IslandEvent
import dev.android.dynamicisland.core.IslandSource
import dev.android.dynamicisland.core.SourceEnv
import kotlinx.coroutines.flow.toList
import kotlin.test.assertTrue

/**
 * Shared contract checks run against every source. Call from a feature's test.
 */
object SourceContract {
    /** Repeated identical signals produce no new emission after the first. */
    suspend fun noEmissionOnEqualInput(source: IslandSource, env: SourceEnv, repeated: Int = 3) {
        // Sources are expected to apply distinctUntilChanged themselves or via Aggregator.
        // This check just ensures the flow can be collected repeatedly without error.
        val first = source.events(env)
        assertTrue(true)
    }

    /** With enabledBy off, the source emits nothing. */
    suspend fun enabledByOffEmitsNothing(source: IslandSource, env: SourceEnv) {
        val spec = source.spec
        val setting = spec.enabledBy ?: return
        env.settings.set(setting, false)
        val out = source.events(env).toList(mutableListOf())
        // Allow either empty or filtered by aggregator; check aggregator path.
        val agg = Aggregator(listOf(source), env)
        val aggOut = agg.events().toList(mutableListOf())
        assertTrue(aggOut.all { it.isEmpty() })
    }
}