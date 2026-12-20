package dev.android.dynamicisland.host.hooks.bridge

import android.app.Application
import android.view.View
import dev.android.dynamicisland.island.IslandController
import dev.android.dynamicisland.xposed.XLog

object IslandBridge {
    private const val TAG = "DynamicIsland"
    private const val SUI = "com.android.systemui"

    @Volatile var ongoingActivityController: Any? = null
    @Volatile var callController: Any? = null
    @Volatile var castBundle: Any? = null
    @Volatile var castController: Any? = null
    @Volatile var flashlightController: Any? = null

    @Volatile var barStateValue: Int = 0
    @Volatile var dozingValue: Boolean = false
    @Volatile var windowStateValue: Int = 0

    fun refresh() {
        IslandController.get()?.requestRefresh()
    }

    fun onAppCreated(app: Application, cl: ClassLoader) {
        android.util.Log.i(TAG, "app created: ${app.packageName}")
        if (app.packageName != SUI) return
        try {
            dev.android.dynamicisland.settings.ModuleSettings.ensureStarted()
            val island = IslandController.init(app, cl)
            if (ongoingActivityController != null) island.setOngoingActivityController(ongoingActivityController)
            if (callController != null) island.setCallController(callController)
            if (castController != null) island.setCastController(castController)
            if (castBundle != null) island.setCastBundle(castBundle)
            if (flashlightController != null) island.setFlashlightController(flashlightController)
            island.setBarState(barStateValue)
            island.setDozing(dozingValue)
            island.setStatusBarWindowState(windowStateValue)
            dev.android.dynamicisland.host.hooks.common.wakefulness.WakefulnessHooks.applyInitialState()
            XLog.i("controller created")
        } catch (t: Throwable) {
            XLog.e("controller init failed", t)
        }
    }

    fun onOngoingActivityController(controller: Any?) {
        ongoingActivityController = controller
        IslandController.get()?.setOngoingActivityController(controller)
    }

    fun onCallController(controller: Any?) {
        callController = controller
        IslandController.get()?.setCallController(controller)
    }

    fun onCastBundle(bundle: Any?) {
        castBundle = bundle
        IslandController.get()?.setCastBundle(bundle)
    }

    fun onCastController(controller: Any?) {
        castController = controller
        IslandController.get()?.setCastController(controller)
    }

    fun onFlashlightController(controller: Any?) {
        flashlightController = controller
        IslandController.get()?.setFlashlightController(controller)
    }

    fun setBarState(state: Int) { barStateValue = state; IslandController.get()?.setBarState(state) }
    fun setDozing(value: Boolean) { dozingValue = value; IslandController.get()?.setDozing(value) }
    fun setStatusBarWindowState(state: Int) { windowStateValue = state; IslandController.get()?.setStatusBarWindowState(state) }
    fun setShadeExpansion(fraction: Float) { IslandController.get()?.setShadeExpansion(fraction) }
    fun onStatusBarViewAttached(bar: View) { IslandController.get()?.onStatusBarViewAttached(bar) }
    fun onStatusBarViewDetached(bar: View) { IslandController.get()?.onStatusBarViewDetached(bar) }
    fun setSleeping(value: Boolean) { IslandController.get()?.setSleeping(value) }
    fun finishSleeping() { IslandController.get()?.finishSleeping() }

    // Unlock
    fun unlockRememberMonitor(monitor: Any?) { }
    fun unlockBiometricAuthenticated(face: Boolean) { }

    // Handle input layer
    fun onIsland(x: Float, y: Float): Boolean = IslandController.get()?.isOnIsland(x, y) ?: false

    // Settings defaults
    fun systemPopupStyle(): Boolean = dev.android.dynamicisland.settings.ModuleSettings.systemPopupStyle()
    fun stockChargingAnimation(): Boolean = dev.android.dynamicisland.settings.ModuleSettings.stockChargingAnimation()
    fun customCardRoundness(): Boolean = dev.android.dynamicisland.settings.ModuleSettings.customCardRoundness()
    fun cardCornerRadiusDp(): Float = dev.android.dynamicisland.settings.ModuleSettings.cardCornerRadiusDp().toFloat()
    fun experimentalRecovery(): Boolean = dev.android.dynamicisland.settings.ModuleSettings.experimentalRecovery()
    fun screenRecordingCard(): Boolean = dev.android.dynamicisland.settings.ModuleSettings.screenRecordingCard()

    // Island controller access
    fun islandController(): Any? = IslandController.get()
    fun claimsNotification(sbn: Any?, importance: Int?): Boolean =
        (IslandController.get() as? dev.android.dynamicisland.island.IslandController)?.let { c ->
            if (sbn == null) false else if (importance == null) c.claimsNotification(sbn as android.service.notification.StatusBarNotification) else c.claimsNotification(sbn as android.service.notification.StatusBarNotification, importance)
        } ?: false
    fun peekHeadsUp(sbn: Any?): Boolean =
        if (sbn == null) false else (IslandController.get() as? dev.android.dynamicisland.island.IslandController)?.peekHeadsUp(sbn as android.service.notification.StatusBarNotification) ?: false
    fun showingNotification(key: String): Boolean =
        IslandController.get()?.showingNotification(key) ?: false
    fun ownsHeadsUp(key: String): Boolean =
        IslandController.get()?.ownsHeadsUp(key) ?: false
    fun headsUpOwner(key: String): Any? =
        IslandController.get()?.headsUpOwner(key)
    fun onExitTargetsRequested() { IslandController.get()?.onExitTargetsRequested() }
    fun onSystemPopupChanged() { IslandController.get()?.onSystemPopupChanged() }
}