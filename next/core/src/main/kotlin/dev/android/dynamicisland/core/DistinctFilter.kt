package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Filters consecutive duplicate emissions so unchanged state is not re-presented.
 */
object DistinctFilter {
    fun <T> apply(upstream: Flow<T>): Flow<T> = upstream.distinctUntilChanged()
}