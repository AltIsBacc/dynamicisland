plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.android.dynamicisland.host"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.android.dynamicisland.host"
        minSdk = 35
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.core)

    // YukiHook (confined to host module)
    implementation(libs.yukihook.core)
    implementation(libs.yukihook.runtime.xposed82)
    implementation(libs.yukihook.extension.kavaref)
    ksp(libs.yukihook.compiler)

    // KavaRef (confined to host module)
    implementation(libs.kavaref.core)
    implementation(libs.kavaref.extension)

    compileOnly(files("../../app/libs/xposed-api-82.jar"))
}