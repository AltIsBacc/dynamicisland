package dev.android.dynamicisland.host.hooks

import android.util.Log

/**
 * Bridge between hooks and the island controller. The controller is not migrated yet, so the
 * callbacks are recorded here and can be wired to the real controller later.
 */
object IslandBridge {
    private const val TAG = "DynamicIsland"

    @Volatile var ongoingActivityController: Any? = null
    @Volatile var callController: Any? = null
    @Volatile var castBundle: Any? = null
    @Volatile var castController: Any? = null
    @Volatile var flashlightController: Any? = null

    fun refresh() {
        // The island re-reads stock state here once the controller is wired in.
    }

    fun onOngoingActivityController(controller: Any?) {
        ongoingActivityController = controller
        Log.i(TAG, "captured OngoingActivityController")
    }

    fun onCallController(controller: Any?) {
        callController = controller
        Log.i(TAG, "captured call controller")
    }
}