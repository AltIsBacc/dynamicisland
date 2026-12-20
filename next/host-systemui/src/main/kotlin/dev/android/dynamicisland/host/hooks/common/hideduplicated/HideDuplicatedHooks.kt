package dev.android.dynamicisland.host.hooks.common.hideduplicated
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.service.notification.NotificationListenerService
import dev.android.dynamicisland.host.reflection.Refl

object HideDuplicatedHooks {
    private const val ENTRY = "com.android.systemui.statusbar.notification.collection.NotificationEntry"
    private const val BUILDER = "com.android.systemui.statusbar.notification.collection.listbuilder.ShadeListBuilder"

    fun install(cl: ClassLoader) {
        val entryClass = Refl.findClass(ENTRY, cl) ?: return
        Refl.hookAll(cl, BUILDER, "filterNotifs", SafeHook.before("duplicate copies") { /* snapshot deferred */ })
        Refl.hookAll(cl, BUILDER, "applyFilters", SafeHook.after("duplicate originals") { /* deferred */ })
        android.util.Log.i("DynamicIsland", "hide duplicated registered")
    }

    fun blockedByDoNotDisturb(ranking: NotificationListenerService.Ranking): Boolean {
        return !ranking.matchesInterruptionFilter() ||
            (ranking.suppressedVisualEffects and android.app.NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK) != 0
    }
}