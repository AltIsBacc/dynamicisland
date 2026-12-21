package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DistinctFilterTest {
    @Test
    fun filtersConsecutiveDuplicates() = runTest {
        val out = DistinctFilter.apply(flowOf(1, 1, 2, 2, 3)).toList(mutableListOf())
        assertEquals(listOf(1, 2, 3), out)
    }
}