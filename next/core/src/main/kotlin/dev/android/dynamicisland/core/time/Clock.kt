package dev.android.dynamicisland.core.time

/**
 * Injectable clock. Real implementations use the system clock; tests use a fake.
 */
interface Clock {
    fun nowMillis(): Long
}