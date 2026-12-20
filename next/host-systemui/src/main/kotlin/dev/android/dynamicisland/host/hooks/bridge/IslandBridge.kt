package dev.android.dynamicisland.host.hooks.bridge

import android.app.Application
import android.view.View

object IslandBridge {
    private const val TAG = "DynamicIsland"

    @Volatile var ongoingActivityController: Any? = null
    @Volatile var callController: Any? = null
    @Volatile var castBundle: Any? = null
    @Volatile var castController: Any? = null
    @Volatile var flashlightController: Any? = null

    @Volatile var barStateValue: Int = 0
    @Volatile var dozingValue: Boolean = false
    @Volatile var windowStateValue: Int = 0

    fun refresh() {
        // The island re-reads stock state here once the controller is wired in.
    }

    fun onAppCreated(app: Application, cl: ClassLoader) {
        android.util.Log.i(TAG, "app created: ${app.packageName}")
    }

    fun onOngoingActivityController(controller: Any?) {
        ongoingActivityController = controller
        android.util.Log.i(TAG, "captured OngoingActivityController")
    }

    fun onCallController(controller: Any?) {
        callController = controller
        android.util.Log.i(TAG, "captured call controller")
    }

    fun onCastBundle(bundle: Any?) {
        castBundle = bundle
        android.util.Log.i(TAG, "captured cast bundle")
    }

    fun onCastController(controller: Any?) {
        castController = controller
        android.util.Log.i(TAG, "captured cast controller")
    }

    fun onFlashlightController(controller: Any?) {
        flashlightController = controller
        android.util.Log.i(TAG, "captured flashlight controller")
    }

    fun setBarState(state: Int) { barStateValue = state }
    fun setDozing(value: Boolean) { dozingValue = value }
    fun setStatusBarWindowState(state: Int) { windowStateValue = state }
    fun setShadeExpansion(fraction: Float) { }
    fun onStatusBarViewAttached(bar: View) { }
    fun onStatusBarViewDetached(bar: View) { }
    fun setSleeping(value: Boolean) { }
    fun finishSleeping() { }

    // Unlock
    fun unlockRememberMonitor(monitor: Any?) { }
    fun unlockBiometricAuthenticated(face: Boolean) { }

    // Handle input layer
    fun onIsland(x: Float, y: Float): Boolean = false

    // Settings defaults
    fun systemPopupStyle(): Boolean = false
    fun stockChargingAnimation(): Boolean = false
    fun customCardRoundness(): Boolean = false
    fun cardCornerRadiusDp(): Float = 0f
    fun experimentalRecovery(): Boolean = false
    fun screenRecordingCard(): Boolean = true

    // Island controller access (not migrated yet)
    fun islandController(): Any? = null
    fun claimsNotification(sbn: Any?, importance: Int?): Boolean = false
    fun peekHeadsUp(sbn: Any?): Boolean = false
    fun showingNotification(key: String): Boolean = false
    fun ownsHeadsUp(key: String): Boolean = false
    fun headsUpOwner(key: String): Any? = null
    fun onExitTargetsRequested() { }
    fun onSystemPopupChanged() { }
}