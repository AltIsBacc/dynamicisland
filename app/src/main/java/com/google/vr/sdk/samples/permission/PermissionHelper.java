package com.google.vr.sdk.samples.permission;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;

import java.lang.ref.WeakReference;

/**
 * Fallback stand-in for the class Unreal's native AndroidPermission code looks up by this exact
 * name. Only added to Fortnite's class loader by MainHook when that loader has no copy of its own,
 * so native code gets a valid jclass instead of null (which aborts the process in
 * GetStaticMethodID).
 *
 * Signatures follow Unreal's AndroidPermission plugin:
 *   static boolean checkPermission(String)
 *   static void acquirePermissions(String[])
 */
public final class PermissionHelper {
    private static final int REQUEST_CODE = 0x5046;
    private static volatile WeakReference<Activity> sActivity = new WeakReference<>(null);

    private PermissionHelper() {}

    /** Called from the hook whenever an Activity of the target app resumes. */
    public static void setActivity(Activity activity) {
        sActivity = new WeakReference<>(activity);
    }

    public static boolean checkPermission(String permission) {
        Activity a = sActivity.get();
        if (a == null || permission == null) return false;
        Context c = a.getApplicationContext();
        return c.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    public static void acquirePermissions(final String[] permissions) {
        final Activity a = sActivity.get();
        if (a == null || permissions == null || permissions.length == 0) return;
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.requestPermissions(permissions, REQUEST_CODE);
            }
        });
    }
}
