package dev.android.dynamicisland.host.hooks.common.aospchips
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object AospChipsHooks {
    const val VIEW_MODEL = "com.android.systemui.statusbar.chips.ui.viewmodel.OngoingActivityChipsViewModel"
    private const val INACTIVE = "com.android.systemui.statusbar.chips.ui.model.OngoingActivityChipModel\$Inactive"
    private val SLOTS = arrayOf("screenRecord", "shareToApp", "castToOtherDevice")

    class Feed {
        @Volatile var screenRecord: Any? = null
        @Volatile var shareToApp: Any? = null
        @Volatile var castToOtherDevice: Any? = null
    }

    private val FEED = Feed()
    private var hidden: Any? = null

    fun present(cl: ClassLoader): Boolean = Refl.hasClass(VIEW_MODEL, cl)

    fun feed(): Any = FEED

    fun reset(emptyChip: Any?) {
        hidden = emptyChip
        FEED.screenRecord = null
        FEED.shareToApp = null
        FEED.castToOtherDevice = null
    }

    fun install(cl: ClassLoader, callCovered: () -> Boolean) {
        val inactive = Refl.findClass(INACTIVE, cl) ?: return
        try {
            val ctor = inactive.getDeclaredConstructor()
            ctor.isAccessible = true
            hidden = ctor.newInstance()
        } catch (t: Throwable) {
            return
        }
        // PromotedSource not migrated; skip.
        val hook = SafeHook.before("chip bundle") { p -> cover(p, callCovered()) }
        var compatibility = 0
        for (name in arrayOf("access\$pickMostImportantChip", "access\$createOutputModel", "createOutputModel")) {
            compatibility += Refl.hookAllHierarchy(cl, VIEW_MODEL, name, SafeHook.before("experimental chip bundle") { p ->
                if (IslandBridge.experimentalRecovery()) cover(p, callCovered())
            })
        }
        android.util.Log.i("DynamicIsland", "compatibility chip hooks: $compatibility")
        Refl.hookAll(cl, VIEW_MODEL, "rankChips", hook)
        Refl.hookAll(cl, VIEW_MODEL, "pickMostImportantChip", hook)
    }

    private fun cover(p: de.robv.android.xposed.XC_MethodHook.MethodHookParam, callCovered: Boolean) {
        var bundle: Any? = if (p.args.isNotEmpty()) p.args[0] else null
        if (IslandBridge.experimentalRecovery()) {
            for (arg in p.args) {
                if (arg != null && (Refl.field(arg.javaClass, "screenRecord") != null ||
                        Refl.field(arg.javaClass, "shareToApp") != null || Refl.field(arg.javaClass, "castToOtherDevice") != null)) {
                    bundle = arg; break
                }
            }
        }
        if (bundle != null && takeOut(bundle, callCovered, true)) {
            IslandBridge.onCastBundle(FEED)
        }
    }

    fun takeOut(bundle: Any, callCovered: Boolean, notifsCovered: Boolean): Boolean {
        var changed = false
        for (slot in SLOTS) {
            val model = Refl.get(bundle, slot)
            if (model === hidden) continue
            if (slot == "screenRecord" && !IslandBridge.screenRecordingCard()) {
                changed = changed or setFeed(slot, null)
                continue
            }
            val live = if (isActive(model)) model else null
            changed = changed or setFeed(slot, live)
            if (live != null) Refl.set(bundle, slot, hidden)
        }
        if (callCovered && isActive(Refl.get(bundle, "call"))) {
            Refl.set(bundle, "call", hidden)
        }
        val notifs = Refl.get(bundle, "notifs")
        if (notifsCovered && notifs is List<*> && notifs.isNotEmpty()) {
            Refl.set(bundle, "notifs", emptyList<Any>())
        }
        val feed = StringBuilder()
        for (slot in SLOTS) {
            val value = Refl.get(FEED, slot)
            if (value != null) feed.append(slot).append('=').append(value.javaClass.simpleName).append(' ')
        }
        android.util.Log.i("DynamicIsland", "chip feed: ${if (feed.isEmpty()) "empty" else feed.toString().trim()}")
        return changed
    }

    private fun setFeed(slot: String, model: Any?): Boolean {
        val old = Refl.get(FEED, slot)
        if (old === model) return false
        Refl.set(FEED, slot, model)
        return true
    }

    private fun isActive(model: Any?): Boolean =
        model != null && model.javaClass.name.contains("\$Active")
}