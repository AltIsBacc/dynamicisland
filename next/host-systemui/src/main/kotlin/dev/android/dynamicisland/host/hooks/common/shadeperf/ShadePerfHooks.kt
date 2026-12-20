package dev.android.dynamicisland.host.hooks.common.shadeperf

import android.graphics.drawable.BitmapDrawable
import android.util.Log
import android.util.TypedValue
import android.view.View
import de.robv.android.xposed.XC_MethodHook
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.reflection.Refl
import java.util.LinkedHashMap
import java.util.WeakHashMap

object ShadePerfHooks {
    private const val TAG = "DynamicIsland"
    private const val MAX_FRAMES = 32
    private const val MAX_FRAME_PX = 512
    private const val TRIM_MEMORY_UI_HIDDEN = 20
    private const val BLUR_VIEW = "com.android.systemui.blur.SecQSNewBlurView"

    private val NOISY_TAGS = setOf(
        "QuickPanelLog", "PanelSplitOpenAnimator", "View", "QuickTile", "SwipeToCollapseViewModel",
        "NowBarCardViewModel", "KeyguardUpdateMonitor", "NowBarGradientBlurController",
        "PluginLockMediatorImpl", "ShadeExpansionStateManager", "SecQuickSettingScene", "EditableContainer",
        "SecQpBlurController", "SpannableGrid", "BackgroundBlurDrawable", "SecPanelWindowBlurInteractor",
        "SecPanelWindowBlurBinder", "ExpandableNotifRow", "{OngoingActivityDataHelper}",
        "SecPanelSplitHelper", "{OngoingActivityController}", "ImmersiveScrollAnimator",
        "collectAsStateWithControl", "HoneySpace.OnGoingChip", "NotificationIconManager",
        "PriorityNotiScenarioManager", "LocalImageResolver", "NotificationPanelView", "KeyguardVisible",
        "StackScrollerController", "Tile.CustomTile", "LockscreenNotificationIconsOnlyController",
        "AODNotificationManager", "SamsungMumButtonViewModel", "NowBarUtils", "CentralSurfaces",
        "SamsungHomeStatusBarViewModelExt", "StackScroller", "SystemUIAnalytics",
        "SecPanelExpansionStateRepository", "SecMultiSIMPreferredBarViewModel", "ScrimController",
        "QuickTileBox", "PanelTransitionAnimator", "SamsungHomeStatusBarInteractor", "Highlights", "Bubbles",
        "SatelliteModeObserver", "TileLifecycleManager", "NavBarStateManager",
        "ImmersiveScrollPopOverAnimator", "KeyguardSecIndicationPolicy",
        "SecNotificationsQSContainerController", "HotspotTile", "BackActionInteractor",
        "BLASTBufferQueue_Java", "MultiWindowEdgeDetector", "ImeFocusController"
    )
    private val NOISY_TAG_PREFIXES = arrayOf("VRI[", "NowBarItemManager", "SamsungAnalytics", "QuickTile[")

    private val BLUR_CLEARED = WeakHashMap<View, Boolean>()
    private val FRAMES = object : LinkedHashMap<String, android.graphics.drawable.Drawable.ConstantState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, android.graphics.drawable.Drawable.ConstantState>?): Boolean {
            return size > MAX_FRAMES
        }
    }
    private var skippedTrims = 0

    fun install(cl: ClassLoader) {
        keepGpuCachesOnShadeClose()
        dropDebugStacks(cl)
        dropLogNoise()
        skipRepeatedBlurReset()
        rememberTileFrames()
    }

    private fun keepGpuCachesOnShadeClose() {
        val cls = try { Class.forName("android.view.WindowManagerGlobal") } catch (t: Throwable) { null }
        if (cls == null) return
        Refl.hookAll(cls, "trimMemory", SafeHook.before("ui hidden trim") { p ->
            if (!Integer.valueOf(TRIM_MEMORY_UI_HIDDEN).equals(p.args.getOrNull(0))) return@before
            if (skippedTrims++ == 0) Log.i(TAG, "skipping UI_HIDDEN trims")
            p.result = null
        })
    }

    private fun dropDebugStacks(cl: ClassLoader) {
        Refl.hookAll(cl, "com.android.systemui.qs.animator.QSAnimView", "nowWithDebugCallers",
            SafeHook.before("qs debug callers") { p -> p.result = "" })
        Refl.hookAll(cl, "com.android.systemui.log.QuickPanelLoggerHelper\$PanelStateLogger", "log",
            SafeHook.before("panel state log") { p -> p.result = null })
    }

    private fun isNoisy(tag: String): Boolean {
        if (NOISY_TAGS.contains(tag)) return true
        for (prefix in NOISY_TAG_PREFIXES) {
            if (tag.startsWith(prefix)) return true
        }
        return false
    }

    private fun dropLogNoise() {
        Refl.hookAll(Log::class.java, "println_native", SafeHook.before("log noise") { p ->
            val droppable = p.args.size >= 4
                    && p.args[1] is Int && (p.args[1] as Int) <= Log.INFO
                    && p.args[2] is String && isNoisy(p.args[2] as String)
            if (droppable) p.result = 0
        })
    }

    private fun skipRepeatedBlurReset() {
        val hooked = Refl.hookAll(View::class.java, "semSetBlurInfo", SafeHook.before("blur reset") { p ->
            if (p.args.size != 1) return@before
            if (!BLUR_VIEW.equals(p.thisObject?.javaClass?.name)) return@before
            val blurView = p.thisObject as? View ?: return@before
            if (p.args[0] != null) {
                BLUR_CLEARED.remove(blurView)
            } else if (BLUR_CLEARED.put(blurView, true) != null) {
                p.result = null
            }
        })
        if (hooked == 0) Log.i(TAG, "semSetBlurInfo not found")
    }

    private fun rememberTileFrames() {
        val resourcesImpl = try { Class.forName("android.content.res.ResourcesImpl") } catch (t: Throwable) { null }
        if (resourcesImpl == null) return
        val hooked = Refl.hookAll(resourcesImpl, "loadDrawable", SafeHook.after("tile frames") { p ->
            keepFrame(p)
        })
        if (hooked == 0) Log.i(TAG, "ResourcesImpl.loadDrawable not found")
    }

    private fun keepFrame(p: XC_MethodHook.MethodHookParam) {
        val result = p.result
        if (result !is BitmapDrawable) return
        var value: TypedValue? = null
        for (arg in p.args) {
            if (arg is TypedValue) value = arg
        }
        if (value == null || value.string == null || !value.string.toString().endsWith(".webp")) return
        val frame = result
        if (frame.bitmap == null || frame.bitmap.width > MAX_FRAME_PX || frame.bitmap.height > MAX_FRAME_PX) return
        val state = frame.constantState ?: return
        synchronized(FRAMES) {
            FRAMES[value.string.toString() + "#" + value.density] = state
        }
    }
}
