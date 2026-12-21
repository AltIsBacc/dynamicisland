plugins {
    alias(libs.plugins.android.application)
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":host-systemui"))
    implementation(project(":render"))
}
