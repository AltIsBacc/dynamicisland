package dev.android.dynamicisland.host.hooks.common.capsulehiding
import dev.android.dynamicisland.host.hooks.framework.SafeHook
import dev.android.dynamicisland.host.hooks.bridge.IslandBridge
import dev.android.dynamicisland.host.reflection.Refl

import android.view.View
import de.robv.android.xposed.XC_MethodHook

/**
 * Hides Samsung's stock ongoing-activity chip and the animations that reveal it. The island shows
 * the same information, so the stock chip would be a duplicate.
 */
object CapsuleHidingHooks {
    private const val SUI = "com.android.systemui"
    private const val OA = "$SUI.statusbar.phone.ongoingactivity."
    private const val OA_CONTROLLER = OA + "OngoingActivityController"
    private const val CHIP_ANIMATION_CONTROLLER = OA + "ChipAnimationController"
    private const val STATUS_BAR_BINDER =
        "$SUI.statusbar.pipeline.shared.ui.binder.HomeStatusBarViewBinderImpl"

    @Volatile private var idCapsule = 0
    @Volatile private var idCapsuleContainer = 0
    @Volatile private var idChipsContainer = 0
    @Volatile private var idCastChip = 0
    @Volatile private var idCallChip = 0

    fun ids(): IntArray = intArrayOf(idCapsule, idCapsuleContainer, idChipsContainer, idCastChip, idCallChip)

    fun resolveIds(res: android.content.res.Resources) {
        idCapsule = res.getIdentifier("ongoing_activity_capsule", "id", SUI)
        idCapsuleContainer = res.getIdentifier("samsung_ongoing_activity_chip_container", "id", SUI)
        idChipsContainer = res.getIdentifier("samsung_status_bar_chips_container", "id", SUI)
        idCastChip = res.getIdentifier("samsung_ongoing_cast_chip", "id", SUI)
        idCallChip = res.getIdentifier("ongoing_call_chip", "id", SUI)
    }

    /** One UI 8+ (binder style): the status bar binder adjusts visibility. */
    fun installBinderStyle(cl: ClassLoader) {
        Refl.hookAll(cl, STATUS_BAR_BINDER, "adjustVisibility",
            SafeHook.before("adjustVisibility") { p ->
                goneIfChipView(p, idCapsuleContainer, idChipsContainer, idCastChip, idCallChip)
            })
        Refl.hookAll(cl, OA_CONTROLLER, "updateParentViewVisibility",
            SafeHook.before("updateParentViewVisibility") { p -> keepChipParentGone(p) })
        Refl.hookAll(cl, OA_CONTROLLER, "isChipExpandCondition",
            SafeHook.before("isChipExpandCondition") { p -> p.result = false })
        for (animation in arrayOf("handleOnGoingActivityChipAnimation", "clockViewNudgeAnimation", "handleOnGoingCallChipAnimation")) {
            Refl.hookAll(cl, CHIP_ANIMATION_CONTROLLER, animation,
                SafeHook.before(animation) { p -> p.result = null })
        }
        Refl.hookAll(cl, CHIP_ANIMATION_CONTROLLER, "animateChipShow",
            SafeHook.before("animateChipShow") { p -> keepCapsuleGone(p) })
        Refl.hookAll(cl, OA_CONTROLLER, "sendChipInfoForAppExitAnimation",
            SafeHook.before("sendChipInfoForAppExitAnimation") { p -> redirectExitAnimation(p) })
    }

    /** One UI 7 and 8.0 (fragment style): the capsule shows when shouldVisible says so. */
    fun installFragmentStyle(cl: ClassLoader) {
        Refl.hookAll(cl, OA_CONTROLLER, "shouldVisible",
            SafeHook.before("shouldVisible") { p -> p.result = false })
        for (show in arrayOf("animateChipShow", "showView")) {
            Refl.hookAll(cl, CHIP_ANIMATION_CONTROLLER, show,
                SafeHook.before(show) { p -> keepCapsuleGone(p) })
        }
        for (nudge in arrayOf("nudgeAnimation", "clockViewNudgeAnimation")) {
            Refl.hookAll(cl, CHIP_ANIMATION_CONTROLLER, nudge,
                SafeHook.before(nudge) { p -> p.result = null })
        }
        Refl.hookAll(cl, OA_CONTROLLER, "updateParentViewVisibility",
            SafeHook.before("updateParentViewVisibility") { p -> keepChipParentGone(p) })
    }

    private fun goneIfChipView(p: XC_MethodHook.MethodHookParam, vararg chipIds: Int) {
        if (p.args.isEmpty() || p.args[0] !is View) return
        val view = p.args[0] as View
        if (view.id == View.NO_ID) return
        for (chipId in chipIds) {
            if (view.id == chipId) {
                view.animate().cancel()
                view.visibility = View.GONE
                p.result = null
                return
            }
        }
    }

    private fun keepChipParentGone(p: XC_MethodHook.MethodHookParam) {
        val parent = Refl.get(p.thisObject, "mParentView")
        if (parent is View) {
            parent.animate().cancel()
            parent.visibility = View.GONE
        }
        val showingFlow = Refl.get(p.thisObject, "showingOAChip")
        if (showingFlow != null) {
            Refl.call(showingFlow, "updateState", null, false)
        }
        p.result = null
        IslandBridge.refresh()
    }

    private fun keepCapsuleGone(p: XC_MethodHook.MethodHookParam) {
        if (p.args.isNotEmpty() && p.args[0] is View && (p.args[0] as View).id == idCapsule) {
            (p.args[0] as View).visibility = View.GONE
            p.result = null
        }
    }

    private fun redirectExitAnimation(p: XC_MethodHook.MethodHookParam) {
        IslandBridge.onOngoingActivityController(p.thisObject)
        p.result = null
    }
}