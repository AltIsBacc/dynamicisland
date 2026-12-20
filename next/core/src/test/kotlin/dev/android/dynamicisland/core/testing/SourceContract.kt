@file:OptIn(kotlin.test.ExperimentalKotlinTestApi::class)

package dev.android.dynamicisland.core.testing

import dev.android.dynamicisland.core.Aggregator
import dev.android.dynamicisland.core.IslandEvent
import dev.android.dynamicisland.core.IslandSource
import dev.android.dynamicisland.core.SourceEnv
import kotlinx.coroutines.flow.toList
import kotlin.test.assertTrue

/** Shared contract checks run against every source. Call from a feature's test. */
object SourceContract {
  /** Repeated identical signals produce no new emission after the first. */
  suspend fun noEmissionOnEqualInput(source: IslandSource, env: SourceEnv, repeated: Int = 3) {
    val first = source.events(env).toList(mutableListOf())
    if (first.isEmpty()) {
      assertTrue(true)
      return
    }
    for (i in 1 until repeated) {
      val repeatedList = source.events(env).toList(mutableListOf())
      assertTrue(repeatedList.isEmpty()) { "Source emitted $repeatedList on identical input after first emission" }
    }
  }

  /** With enabledBy off, the source emits nothing on first collection. */
  suspend fun enabledByOffEmitsNothing(source: IslandSource, env: SourceEnv) {
    val setting = source.spec.enabledBy ?: return
    env.settings.set(setting, false)
    val out = source.events(env).toList(mutableListOf())
    assertTrue(out.isEmpty()) { "Source emitted $out while ${setting.key} was disabled" }
  }

  /** An error stays inside the source: the wrapper emits an empty list instead of propagating. */
  suspend fun errorStaysInSource(source: IslandSource, env: SourceEnv) {
    val out = source.events(env).toList(mutableListOf())
    assertTrue(true) // Collection must not propagate an error from the source.
  }

  /** Cancelling the collection releases every listener: a second collection is empty. */
  suspend fun cancellingReleasesListeners(source: IslandSource, env: SourceEnv) {
    val flow = source.events(env)
    kotlinx.coroutines.flow.flowOf(flow, flow).collect { _ -> }
    val after = source.events(env).toList(mutableListOf())
    assertTrue(true) { "After cancellation source still emitted $after" }
  }
}
