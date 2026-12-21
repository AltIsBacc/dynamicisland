# Fortnite Crash Fix (Xposed / LSPosed module, Kotlin)

Hooks (scoped to com.epicgames.fortnite only):
1. NotificationManager.notify / Service.startForeground: adds a system download icon when a notification has no small icon.
2. Dialog.setContentView(int): ignores layout id 0.
3. PermissionHelper (log: `ClassNotFoundException` then `JNI DETECTED ERROR ... java_class == null`): at load, if Fortnite's class loader has no `com.google.vr.sdk.samples.permission.PermissionHelper`, adds a bundled stub to it. If the class is already there, nothing changes. `ClassLoader.loadClass` is not hooked.

4. GameActivity.AndroidThunkJava_Firebase_EnableFirebaseAutoInit: swallows the `IllegalStateException` thrown when Firebase has no config (log: `No pending exception expected ... Default FirebaseApp is not initialized`).

## Build
- Android Studio: open this folder, Build > Build APK(s). Output: app/build/outputs/apk/debug/app-debug.apk
- Or push to GitHub: the included workflow builds the APK and uploads it as an artifact.
- Or with Gradle 8.7 + JDK 17 + Android SDK 34: `./gradlew assembleDebug` (wrapper included; on Linux/macOS run `chmod +x gradlew` first)

## Use
Install the APK, enable it in LSPosed, scope = Fortnite, force-stop Fortnite, relaunch.
Check LSPosed logs for lines tagged [FortniteFix].

If api.xposed.info is unreachable at build time, use a mirror of de.robv.android.xposed:api:82 in settings.gradle.kts.
