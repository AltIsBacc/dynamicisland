package dev.android.dynamicisland.host.hooks.common.datachange
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge
import dev.android.dynamicisland.host.reflection.Refl

/**
 * Captures the stock ongoing-activity controller and refreshes the island after every change to
 * the stock activity list.
 */
object DataChangeHooks {
    private const val SUI = "com.android.systemui"
    private const val OA = "$SUI.statusbar.phone.ongoingactivity."
    private const val OA_CONTROLLER = OA + "OngoingActivityController"
    private const val OA_DATA_HELPER = OA + "OngoingActivityDataHelper"

    private val OA_CONTROLLER_CHANGES = arrayOf(
        "onAsyncInflationFinished", "OaDataListChanged", "add\$1", "update", "update\$1\$1",
        "remove", "updateMediaChipData", "removeOngoingActivityData", "killGhost",
    )
    private val OA_DATA_HELPER_CHANGES = arrayOf(
        "removeOngoingActivityByKey", "updateOngoingList", "notifyUpdateItemNowbarObservers",
        "notifyRemoveItemNowbarObservers", "setBaseActivityComponentName", "notifyRankingStateChanged",
    )

    fun install(cl: ClassLoader) {
        Refl.hookConstructors(cl, OA_CONTROLLER, SafeHook.after("OA ctor") { p ->
            IslandBridge.onOngoingActivityController(p.thisObject)
        })
        refreshAfter(cl, OA_CONTROLLER, "OA change", *OA_CONTROLLER_CHANGES)
        refreshAfter(cl, OA_DATA_HELPER, "OA change", *OA_DATA_HELPER_CHANGES)
    }

    private fun refreshAfter(cl: ClassLoader, className: String, label: String, vararg methods: String) {
        val hook = SafeHook.after(label) { IslandBridge.refresh() }
        for (method in methods) {
            Refl.hookAll(cl, className, method, hook)
        }
    }
}