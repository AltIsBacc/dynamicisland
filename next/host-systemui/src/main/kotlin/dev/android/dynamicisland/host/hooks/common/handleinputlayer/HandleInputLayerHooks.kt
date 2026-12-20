package dev.android.dynamicisland.host.hooks.common.handleinputlayer
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge

import android.view.MotionEvent
import dev.android.dynamicisland.host.reflection.Refl

object HandleInputLayerHooks {
    private val LISTENERS = arrayOf(
        "com.android.wm.shell.windowdecor.viewholder.MultiTaskingHandleViewHolder\$createStatusBarInputLayer\$2",
        "com.android.wm.shell.windowdecor.viewholder.MultiTaskingHandleViewHolder\$createStatusBarInputLayer\$4",
        "com.android.wm.shell.windowdecor.viewholder.AppHandleViewHolder\$createStatusBarInputLayer\$2",
    )
    private var islandGesture = -1L

    fun install(cl: ClassLoader) {
        var hooked = 0
        for (listener in LISTENERS) {
            if (!Refl.hasClass(listener, cl)) continue
            hooked += Refl.hookAll(cl, listener, "onTouch", SafeHook.before("handle input layer touch") { p ->
                if (p.args.size == 2 && p.args[1] is MotionEvent) {
                    val ev = p.args[1] as MotionEvent
                    if (skips(ev)) p.result = false
                }
            })
        }
        android.util.Log.i("DynamicIsland", "handle input layer: $hooked touch listeners")
    }

    fun skips(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            islandGesture = if (IslandBridge.onIsland(event.rawX, event.rawY)) event.downTime else -1L
        }
        return islandGesture == event.downTime
    }
}