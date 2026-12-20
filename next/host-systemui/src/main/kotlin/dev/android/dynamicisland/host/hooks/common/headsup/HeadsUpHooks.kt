package dev.android.dynamicisland.host.hooks.common.headsup
import dev.android.dynamicisland.host.hooks.common.hideduplicated.HideDuplicatedHooks
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.service.notification.StatusBarNotification
import dev.android.dynamicisland.host.reflection.Refl
import de.robv.android.xposed.XC_MethodHook
import java.lang.reflect.Method
import java.util.TreeSet

object HeadsUpHooks {
    private const val MANAGER = "com.android.systemui.statusbar.notification.headsup.HeadsUpManagerImpl|com.android.systemui.statusbar.phone.HeadsUpManagerPhone"
    private const val DECISION_PROVIDER = "com.android.systemui.statusbar.notification.interruption.VisualInterruptionDecisionProviderImpl"
    private const val EDGE_SUPPRESSOR = "com.android.systemui.statusbar.notification.interruption.EdgeLightingSuppressor"
    private const val EDGE_CONDITIONS = "com.android.systemui.edgelighting.SystemUIConditionListenerService\$1"

    @Volatile private var manager: Any? = null
    private val DECIDING = ThreadLocal<Array<Any?>>()
    private val EXPECTED = LinkedHashMap<String, Long>()
    private const val EXPECTED_MS = 6000L

    // call tracking
    private val CALL_NAMES = arrayOf("decision", "pin", "update", "listener")
    private val CALLS = IntArray(CALL_NAMES.size)
    private val LAST = arrayOfNulls<String>(CALL_NAMES.size)
    private val DECISION = 0; private val PIN = 1; private val UPDATE = 2; private val LISTENER = 3

    fun install(cl: ClassLoader) {
        val decision = Refl.hookAll(cl, MANAGER, "shouldHeadsUpBecomePinned", SafeHook.after("heads-up to island") { p -> afterPinDecision(p) })
        val listener = Refl.hookAll(cl, MANAGER, "addListener", SafeHook.after("heads-up manager") { p -> manager = p.thisObject; called(LISTENER, null) })
        val update = Refl.hookAll(cl, MANAGER, "updateNotificationInternal", SafeHook.after("heads-up manager") { p -> manager = p.thisObject; called(UPDATE, null) })
        val pin = Refl.hookAll(cl, MANAGER, "setEntryPinned", SafeHook.before("heads-up pin to island") { p -> beforeSetPinned(p) })
        val type = Refl.findClass(MANAGER, cl)
        android.util.Log.i("DynamicIsland", "heads-up hooks: ${type?.name ?: "no manager class"}: shouldHeadsUpBecomePinned x$decision, setEntryPinned x$pin, updateNotificationInternal x$update, addListener x$listener")
        if (Refl.hasClass(EDGE_CONDITIONS, cl)) {
            Refl.hookAll(cl, EDGE_CONDITIONS, "isRowPinned", SafeHook.after("edge lighting popup") { p -> afterEdgeRowPinned(p) })
        }
        val suppressor = if (Refl.hasClass(EDGE_SUPPRESSOR, cl))
            Refl.hookAll(cl, EDGE_SUPPRESSOR, "shouldSuppress", SafeHook.after("edge lighting suppressor") { p -> afterEdgeSuppress(p) }) else -1
        var decisions = 0
        for (method in arrayOf("makeAndLogHeadsUpDecision", "makeUnloggedHeadsUpDecision")) {
            decisions += Refl.hookAll(cl, DECISION_PROVIDER, method, SafeHook.before("banner decision") { p -> beforeDecision(p) })
            decisions += Refl.hookAll(cl, DECISION_PROVIDER, method, SafeHook.after("banner decision") { p -> afterDecision(p) })
        }
        android.util.Log.i("DynamicIsland", "brief pop-up suppressor: ${if (suppressor < 0) "this System UI has none" else "shouldSuppress x$suppressor"}, banner decision hooks x$decisions")
    }

    private fun beforeDecision(p: XC_MethodHook.MethodHookParam) {
        if (DECIDING.get() == null && p.args.isNotEmpty() && p.args[0] != null) DECIDING.set(arrayOf(p.args[0], p.method, null))
    }

    private fun afterDecision(p: XC_MethodHook.MethodHookParam) {
        val state = DECIDING.get() ?: return
        if (state[1] != p.method) return
        DECIDING.remove()
        if (p.hasThrowable() || p.result == null) return
        val entry = state[0] ?: return
        val sbn = Refl.get(entry, "mSbn")
        if (sbn !is StatusBarNotification) return
        if (!java.lang.Boolean.TRUE.equals(Refl.get(p.result, "shouldInterrupt"))) return
        if (IslandBridge.systemPopupStyle()) return
        val controller = IslandBridge.islandController()
        if (controller == null) return
        val claimed = if (state[2] != null) java.lang.Boolean.TRUE == state[2] else IslandBridge.claimsNotification(sbn, importanceOf(entry))
        if (claimed) expect(sbn.key, android.os.SystemClock.uptimeMillis())
    }

    @Synchronized
    fun expect(key: String?, now: Long) {
        if (key == null) return
        EXPECTED.values.removeIf { now - it >= EXPECTED_MS }
        EXPECTED[key] = now
    }

    @Synchronized
    fun expected(key: String?, now: Long): Boolean {
        val at = key?.let { EXPECTED[it] } ?: return false
        return now - at < EXPECTED_MS
    }

    @Synchronized
    fun forgetExpected() { EXPECTED.clear() }

    private fun blockedByDoNotDisturb(entry: Any?): Boolean {
        val ranking = if (entry == null) null else Refl.get(entry, "mRanking")
        return ranking is android.service.notification.NotificationListenerService.Ranking &&
            HideDuplicatedHooks.blockedByDoNotDisturb(ranking)
    }

    private fun afterEdgeSuppress(p: XC_MethodHook.MethodHookParam) {
        if (p.hasThrowable() || !java.lang.Boolean.TRUE.equals(p.result) || p.args.isEmpty() || p.args[0] == null) return
        val state = DECIDING.get()
        val inside = state != null && state[0] == p.args[0]
        val controller = IslandBridge.islandController()
        val sbn = Refl.get(p.args[0], "mSbn")
        if (controller == null || sbn !is StatusBarNotification) return
        val claimed = inside && !IslandBridge.systemPopupStyle() && !blockedByDoNotDisturb(p.args[0]) &&
            IslandBridge.claimsNotification(sbn, importanceOf(p.args[0]))
        if (inside) state!![2] = claimed
        val flipped = flippedSuppression(true, IslandBridge.systemPopupStyle(), inside, blockedByDoNotDisturb(p.args[0]), claimed)
        if (!flipped) {
            p.result = false
            android.util.Log.i("DynamicIsland", "brief pop-up style: banner allowed so the island can take it: ${sbn.packageName}")
        }
    }

    fun flippedSuppression(original: Boolean, systemPopupStyle: Boolean, insideItsDecision: Boolean, blocked: Boolean, claimed: Boolean): Boolean =
        original && !(!systemPopupStyle && insideItsDecision && !blocked && claimed)

    fun holdsBackPopup(expected: Boolean, islandHasIt: Boolean): Boolean = expected || islandHasIt

    private fun importanceOf(entry: Any?): Int? {
        val ranking = if (entry == null) null else Refl.get(entry, "mRanking")
        return if (ranking is android.service.notification.NotificationListenerService.Ranking) ranking.importance else null
    }

    private fun beforeSetPinned(p: XC_MethodHook.MethodHookParam) {
        manager = p.thisObject
        val pinnedEntry = if (p.args.isNotEmpty() && p.args[0] != null) Refl.get(p.args[0], "mEntry") else null
        called(PIN, "status ${if (p.args.size > 1) p.args[1] else "missing"}" +
            (if (p.args.size > 2) ", reason ${p.args[2]}" else "") + ", ${p.args.size} arguments")
        if (IslandBridge.systemPopupStyle()) return
        if (p.args.size < 2 || p.args[0] == null || p.args[1] == null || p.args[1].toString() != "PinnedBySystem") return
        val notificationEntry = Refl.get(p.args[0], "mEntry")
        val sbn = if (notificationEntry == null) null else Refl.get(notificationEntry, "mSbn")
        val notPinned = Refl.getStatic(p.args[1].javaClass, "NotPinned")
        val controller = IslandBridge.islandController()
        if (notPinned != null && controller != null && sbn is StatusBarNotification &&
            IslandBridge.peekHeadsUp(sbn)) {
            android.util.Log.i("DynamicIsland", "heads-up pin by system taken over: ${sbn.packageName}")
            p.args[1] = notPinned
        }
    }

    private fun afterPinDecision(p: XC_MethodHook.MethodHookParam) {
        manager = p.thisObject
        val asked = if (p.args.isNotEmpty()) p.args[0] else null
        called(DECISION, (if (p.hasThrowable()) "failed" else p.result.toString()) + " for " + asked?.let { Refl.get(it, "mSbn") }?.let { "..." } ?: "null")
        if (IslandBridge.systemPopupStyle()) return
        val entry = if (p.args.isNotEmpty()) p.args[0] else null
        val sbn = if (entry == null) null else Refl.get(entry, "mSbn")
        val app = if (sbn is StatusBarNotification) sbn.packageName else "?"
        if (p.hasThrowable() || !java.lang.Boolean.TRUE.equals(p.result) || entry == null) {
            android.util.Log.i("DynamicIsland", "heads-up pin decision: $app -> ${if (p.hasThrowable()) "failed" else p.result} (not pinned by the system)")
            return
        }
        val controller = IslandBridge.islandController()
        val taken = controller != null && sbn is StatusBarNotification && IslandBridge.peekHeadsUp(sbn as StatusBarNotification)
        if (taken) p.result = false
        android.util.Log.i("DynamicIsland", "heads-up pin decision: $app -> ${if (taken) "taken by the island" else "left to the stock banner"}")
    }

    private fun afterEdgeRowPinned(p: XC_MethodHook.MethodHookParam) {
        if (p.hasThrowable() || java.lang.Boolean.TRUE.equals(p.result) || p.args.isEmpty() || p.args[0] !is String) return
        if (IslandBridge.systemPopupStyle()) {
            if (nativePopupPending(p.args[0] as String)) p.result = true
            return
        }
        val key = p.args[0] as String
        val controller = IslandBridge.islandController()
        val has = controller != null && IslandBridge.showingNotification(key)
        if (holdsBackPopup(expected(key, android.os.SystemClock.uptimeMillis()), has)) {
            p.result = true
            android.util.Log.i("DynamicIsland", "edge lighting popup held back for the island: $key")
        }
    }

    fun nativePopupPending(key: String): Boolean {
        val heads = manager ?: return false
        return java.lang.Boolean.TRUE == status(heads, key)
    }

    @Synchronized
    fun called(which: Int, detail: String?) {
        CALLS[which]++
        if (detail != null) LAST[which] = detail
        val all = StringBuilder()
        for (i in CALL_NAMES.indices) {
            if (i > 0) all.append("; ")
            all.append(CALL_NAMES[i]).append(" x").append(CALLS[i])
            if (LAST[i] != null) all.append(" (last: ").append(LAST[i]).append(')')
        }
        android.util.Log.i("DynamicIsland", "heads-up calls: $all")
    }

    fun status(heads: Any, key: String): Boolean? {
        val m = Refl.method(heads.javaClass, "getHeadsUpEntry", 1)
        if (m != null) {
            return try { m.invoke(heads, key) != null } catch (t: Throwable) { null }
        }
        for (accessor in arrayOf("getHeadsUpEntryList", "getAllEntries")) {
            val mm = Refl.method(heads.javaClass, accessor, 0) ?: continue
            val entries = try { mm.invoke(heads) } catch (t: Throwable) { continue }
            val iterable = if (entries is Map<*, *>) entries.values else entries
            if (iterable !is Iterable<*>) continue
            var readable = true
            for (e in iterable) {
                val sbn = notificationOf(e)
                if (sbn == null) readable = false
                else if (key == sbn.key) return true
            }
            if (readable) return false
        }
        return null
    }

    private fun notificationOf(entry: Any?): StatusBarNotification? {
        var cur = entry
        var depth = 0
        while (cur != null && depth < 3) {
            if (cur is StatusBarNotification) return cur
            val getSbn = Refl.method(cur.javaClass, "getSbn", 0)
            if (getSbn != null) {
                val v = try { getSbn.invoke(cur) } catch (t: Throwable) { null }
                if (v is StatusBarNotification) return v
            }
            var nested: Any? = null
            for (name in arrayOf("mSbn", "mEntry", "entry")) {
                val f = Refl.field(cur.javaClass, name)
                if (f != null) {
                    val v = try { f.get(cur) } catch (t: Throwable) { null }
                    if (v != null) { nested = v; break }
                }
            }
            cur = nested
            depth++
        }
        return null
    }

    fun dismissStock(key: String?): String {
        if (IslandBridge.systemPopupStyle()) return "system popup retains its native lifetime"
        return "not currently owned by the island"
    }
}