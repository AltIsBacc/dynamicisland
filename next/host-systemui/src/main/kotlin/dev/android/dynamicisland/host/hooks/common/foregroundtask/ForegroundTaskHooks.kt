package dev.android.dynamicisland.host.hooks.common.foregroundtask
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import dev.android.dynamicisland.host.reflection.Refl

object ForegroundTaskHooks {
    fun install(cl: ClassLoader) {
        var attached = 0
        val hook = SafeHook.after("foreground task change") { IslandBridge.refresh() }
        for (name in arrayOf(
            "com.android.systemui.shared.system.TaskStackChangeListeners\$Impl",
            "com.android.wm.shell.common.TaskStackListenerImpl",
        )) {
            if (!Refl.hasClass(name, cl)) continue
            for (method in arrayOf("onTaskStackChanged", "onTaskMovedToFront", "onTaskFocusChanged",
                "onActivityPinned", "onActivityUnpinned")) {
                attached += Refl.hookAllHierarchy(cl, name, method, hook)
            }
        }
        android.util.Log.i("DynamicIsland", "foreground task hooks: $attached")
    }
}