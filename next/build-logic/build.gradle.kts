plugins {
    `kotlin-dsl`
}

repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    implementation("com.android.tools.build:gradle:9.5.3")
    implementation("com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:2.3.16")
}
