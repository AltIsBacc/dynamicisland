plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.android.dynamicisland.host"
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
    buildFeatures {
        buildConfig = true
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

val compileCompositionSamplingStubs = tasks.register<JavaCompile>("compileCompositionSamplingStubs") {
    source(file("../../tools/framework-stubs/android/view/CompositionSamplingListener.java"))
    val sdk = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT") ?: error("Set ANDROID_HOME or ANDROID_SDK_ROOT")
    classpath = files("$sdk/platforms/android-37/android.jar")
    sourceCompatibility = android.compileOptions.sourceCompatibility.toString()
    targetCompatibility = android.compileOptions.targetCompatibility.toString()
    destinationDirectory.set(layout.buildDirectory.dir("generated/stubs/composition-sampling/classes"))
    options.encoding = "UTF-8"
}

val compositionSamplingStubsJar = tasks.register<Jar>("compositionSamplingStubsJar") {
    from(compileCompositionSamplingStubs.flatMap { it.destinationDirectory })
    destinationDirectory.set(layout.buildDirectory.dir("generated/stubs/composition-sampling"))
    archiveFileName.set("composition-sampling-stubs.jar")
}

val materialJava = layout.buildDirectory.dir("generated/source/material")
val generateMaterialShader = tasks.register("generateMaterialShader") {
    val source = file("src/main/resources/dev/android/dynamicisland/material/frosted.agsl")
    val target = materialJava.map { it.file("dev/android/dynamicisland/island/material/FrostedShaderSource.java") }
    inputs.file(source)
    outputs.file(target)
    doLast {
        val output = target.get().asFile
        output.parentFile.mkdirs()
        val raw = source.readText(Charsets.UTF_8)
        val escaped = raw
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        output.writeText(
            "package dev.android.dynamicisland.island.material;\n" +
                "final class FrostedShaderSource {\n" +
                "    static final String CODE = \"$escaped\";\n" +
                "    private FrostedShaderSource() {}\n}\n",
            Charsets.UTF_8
        )
    }
}
android.sourceSets.getByName("main").java.srcDir(materialJava.get().asFile)
tasks.named("preBuild").configure { dependsOn(generateMaterialShader) }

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

    testImplementation(libs.junit.jupiter)
}

apply(from = rootProject.file("gradle/localization.gradle"))
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    useJUnitPlatform()
}
