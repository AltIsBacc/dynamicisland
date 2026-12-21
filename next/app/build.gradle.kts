plugins {
    id("android-application")
}

android {
    namespace = "dev.android.dynamicisland.app"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.android.dynamicisland.host"
        minSdk = 35
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(project(":host-systemui"))
    implementation(project(":render"))
}
