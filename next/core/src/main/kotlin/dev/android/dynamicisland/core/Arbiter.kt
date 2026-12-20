package dev.android.dynamicisland.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/** Animation hints for the next list update. */
object Hint {
    const val NONE = 0
    const val TO_LEFT = 1
    const val FROM_LEFT = 2
}

/** Outcome of [Arbiter.arrange]. */
data class Arrangement(
    val shown: List<IslandEvent>,
    val bubbled: List<IslandEvent>,
    val hint: Int = Hint.NONE,
    val flyIn: Boolean = false,
    val nextDeferredAt: Long = Long.MAX_VALUE,
)

/**
 * Turns a freshly gathered list of events into the one the presenter gets:
 * fly-in deferral after the foreground app leaves, boosting, minimizing into
 * the bubble, ordering and manual cycling. Pure state machine; no Android.
 */
class Arbiter(
    private val flyInDelayMs: Long = 260L,
) {
    private val hiddenLastTime = linkedSetOf<EventKey>()
    private val shownKeys = linkedSetOf<EventKey>()
    private val shownOrder = mutableListOf<EventKey>()
    private val cycleOrder = mutableListOf<EventKey>()
    private val deferredUntil = linkedMapOf<EventKey, Long>()
    private val boostedAt = linkedMapOf<EventKey, Long>()
    private val bubble = mutableListOf<EventKey>()
    private var pinnedKey: EventKey? = null
    private val ring = mutableListOf<EventKey>()
    private var pendingHint: Int = Hint.NONE

    fun arrange(items: List<IslandEvent>, hiddenByForeground: Set<EventKey> = emptySet(), now: Long): Arrangement {
        val present = linkedSetOf<EventKey>()
        present += hiddenByForeground
        for (item in items) present += item.key

        // drop state for items no longer present
        deferredUntil.keys.retainAll(present)
        boostedAt.keys.retainAll(present)
        bubble.retainAll(present)

        var nextDeferred = Long.MAX_VALUE
        var flyIn = false
        val bubbled = linkedMapOf<EventKey, IslandEvent>()
        val kept = mutableListOf<IslandEvent>()

        for (item in items) {
            if (item.key in hiddenLastTime && item.key !in shownKeys) {
                // foreground app just went away: let the item fly in again after a short delay
                deferredUntil[item.key] = now + flyInDelayMs
                boostedAt[item.key] = now
                bubble.remove(item.key)
                pinnedKey = null
            }
            val until = deferredUntil[item.key]
            if (until != null) {
                if (until > now) {
                    nextDeferred = minOf(nextDeferred, until)
                    continue
                }
                deferredUntil.remove(item.key)
                flyIn = true
            }
            if (item.key in bubble) {
                bubbled[item.key] = item
                continue
            }
            kept.add(item)
        }

        hiddenLastTime.clear()
        hiddenLastTime += hiddenByForeground
        kept.sortWith(::byBoostThenRank)

        val popups = mutableListOf<IslandEvent>()
        val resting = mutableListOf<IslandEvent>()
        for (item in kept) {
            if (item.transientPopup) popups += item else resting += item
        }
        val shown = mutableListOf<IslandEvent>()
        shown += popups
        shown += rotateToPinned(resting)

        val wasVisible = shownKeys.isNotEmpty()
        shownKeys.clear()
        shownOrder.clear()
        cycleOrder.clear()
        for (item in shown) {
            shownKeys += item.key
            shownOrder += item.key
            if (!item.transientPopup) cycleOrder += item.key
        }

        val bubbledInOrder = mutableListOf<IslandEvent>()
        for (key in bubble) {
            val hidden = bubbled[key]
            if (hidden != null) bubbledInOrder += hidden
        }

        val hint = pendingHint
        pendingHint = Hint.NONE
        return Arrangement(
            shown = shown,
            bubbled = bubbledInOrder,
            hint = hint,
            flyIn = flyIn && wasVisible,
            nextDeferredAt = nextDeferred,
        )
    }

    private fun byBoostThenRank(a: IslandEvent, b: IslandEvent): Int {
        if (a.priority != b.priority && a.transientPopup == b.transientPopup) {
            // popup tiers: handled by separate split; here compare popupPriority via priority only
        }
        // popupPriority not on event; use transientPopup flag: popups sorted first already split out.
        val boostA = boostedAt[a.key]
        val boostB = boostedAt[b.key]
        if (boostA != null || boostB != null) {
            if (boostA == null) return 1
            if (boostB == null) return -1
            if (boostA != boostB) return boostB.compareTo(boostA)
        }
        if (a.priority != b.priority) return b.priority.compareTo(a.priority)
        return b.key.toString().compareTo(a.key.toString())
    }

    private fun rotateToPinned(sorted: List<IslandEvent>): List<IslandEvent> {
        val pinned = pinnedKey ?: return sorted
        val byKey = linkedMapOf<EventKey, IslandEvent>()
        for (item in sorted) byKey[item.key] = item
        val keys = byKey.keys
        if (!ring.containsAll(keys) || pinned !in byKey) {
            pinnedKey = null
            ring.clear()
            return sorted
        }
        ring.retainAll(keys)
        val start = ring.indexOf(pinned)
        if (start < 0) {
            pinnedKey = null
            ring.clear()
            return sorted
        }
        val rotated = mutableListOf<IslandEvent>()
        for (n in 0 until ring.size) {
            val key = ring[(start + n) % ring.size]
            byKey[key]?.let { rotated += it }
        }
        return rotated
    }

    /** @return false when there is nothing to cycle through */
    fun cycle(direction: Int): Boolean {
        if (cycleOrder.size < 2) return false
        if (pinnedKey == null) {
            ring.clear()
            ring += cycleOrder
        }
        val current = ring.indexOf(cycleOrder.firstOrNull())
        pinnedKey = ring[Math.floorMod(current + direction, ring.size)]
        pendingHint = if (direction > 0) Hint.TO_LEFT else Hint.FROM_LEFT
        return true
    }

    /** @return false when the item is unknown or already in the bubble */
    fun minimize(item: IslandEvent): Boolean {
        if (item.key in bubble) return false
        bubble += item.key
        boostedAt.remove(item.key)
        pendingHint = Hint.TO_LEFT
        return true
    }

    /** Brings the most recently minimized item back to the front. */
    fun restore(now: Long = System.currentTimeMillis()): Boolean {
        if (bubble.isEmpty()) return false
        boostedAt[bubble.removeAt(bubble.size - 1)] = now
        pendingHint = Hint.FROM_LEFT
        return true
    }

    fun hasMinimized(): Boolean = bubble.isNotEmpty()

    /** Expose for tests. */
    val isPinned: Boolean get() = pinnedKey != null
}