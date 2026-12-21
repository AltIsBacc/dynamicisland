@file:OptIn(kotlin.test.ExperimentalKotlinTestApi::class)

package dev.android.dynamicisland.core.testing

import dev.android.dynamicisland.core.event.IslandEvent
import dev.android.dynamicisland.core.source.IslandSource
import dev.android.dynamicisland.core.source.SourceEnv
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import kotlin.test.assertTrue

/**
 * Shared contract checks run against every source. Call from a feature's test.
 * All checks work on live flows: collection runs in a bounded virtual-time window.
 */
object SourceContract {
    /** How long the checks watch a source that does not complete by itself. */
    private const val OBSERVE_MS = 100L
    /** How long cancellation may take before it counts as not stopping the work. */
    private const val STOP_MS = 100L

    private suspend fun observe(source: IslandSource, env: SourceEnv): List<List<IslandEvent>> {
        val out = mutableListOf<List<IslandEvent>>()
        withTimeoutOrNull(OBSERVE_MS) {
            source.events(env).collect { out += it }
        }
        return out
    }

    /** Equal input with no new signal must not produce a new emission. */
    suspend fun noEmissionOnEqualInput(source: IslandSource, env: SourceEnv) {
        val out = observe(source, env)
        assertTrue(out.size <= 1) { "Source emitted ${out.size} times without new input: $out" }
    }

    /** The source must emit its first state at once; it must not wait for a signal. */
    suspend fun firstEmissionIsNotWithheld(source: IslandSource, env: SourceEnv) {
        val out = observe(source, env)
        assertTrue(out.isNotEmpty()) { "Source withheld its first emission" }
    }

    /** With enabledBy off, the source emits only empty lists. */
    suspend fun enabledByOffEmitsNothing(source: IslandSource, env: SourceEnv) {
        val setting = source.spec.enabledBy ?: return
        env.settings.set(setting, false)
        val out = observe(source, env)
        assertTrue(out.all { it.isEmpty() }) { "Source emitted $out while ${setting.key} was disabled" }
    }

    /** An error stays inside the source: it never escapes the flow to the collector. */
    suspend fun errorStaysInSource(source: IslandSource, env: SourceEnv) {
        var failure: Throwable? = null
        try {
            observe(source, env)
        } catch (e: Throwable) {
            failure = e
        }
        assertTrue(failure == null) { "Source threw ${failure} out of its flow" }
    }

    /** Cancelling the collection stops the source's work promptly. */
    suspend fun cancellingStopsTheWork(source: IslandSource, env: SourceEnv) = coroutineScope {
        val job = launch { source.events(env).collect { } }
        yield()
        delay(1)
        job.cancel()
        val stopped = withTimeoutOrNull(STOP_MS) {
            job.join()
            true
        } ?: false
        assertTrue(stopped) { "Source kept working after its collection was cancelled" }
    }
}
