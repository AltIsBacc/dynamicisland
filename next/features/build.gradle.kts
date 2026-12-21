plugins {
    id("android-library")
}

android {
    namespace = "dev.android.dynamicisland.features"
    compileSdk = 37
}

dependencies {
    implementation(project(":core"))
    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit.platform.launcher)
    testImplementation(libs.kotlin.test)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

val verifyLayoutTask = tasks.register("verifyLayout") {
    group = "verification"
    description = "Verifies source file layout rules for features"
    doLast {
        val rootPackage = "dev.android.dynamicisland.features"
        val banned = setOf("util", "utils", "helpers", "misc", "base")
        val sourceRoots = listOf(file("src/main/kotlin"), file("src/test/kotlin"))
        val violations = mutableListOf<String>()
        val typeDeclRegex = Regex("^(?:(?:public|internal|private|protected|open|abstract|final|data|sealed|value|annotation)\\s+)*(class|interface|object|enum)\\b")
        for (root in sourceRoots) {
            if (!root.exists()) continue
            val ktFiles = root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            ktFiles.groupBy { it.parentFile }.forEach { (dir, files) ->
                if (files.size > 8) violations += "Folder has ${files.size} source files (max 8): ${dir.relativeTo(root)}"
            }
            for (f in ktFiles) {
                val rel = f.relativeTo(root)
                val relPath = rel.path.replace('\\', '/')
                val parentRel = (rel.parent ?: "").replace('\\', '/')
                parentRel.split('/').filter { it.isNotEmpty() }.forEach { part ->
                    if (part.lowercase() in banned) violations += "Banned folder name '$part' in $relPath"
                }
                val declaredPkg = f.readLines().firstOrNull { it.trim().startsWith("package ") }?.trim()?.removePrefix("package ")?.trim()?.removeSuffix(";") ?: ""
                val expectedPkg = if (parentRel.isEmpty()) "" else parentRel.replace('/', '.')
                if (expectedPkg == rootPackage) violations += "File in module root package: $relPath"
                if (expectedPkg.isNotEmpty() && declaredPkg != expectedPkg) violations += "Package mismatch in $relPath: declared '$declaredPkg', expected '$expectedPkg'"
                val typeCount = f.readLines().count { line -> line == line.trimStart() && typeDeclRegex.containsMatchIn(line) }
                if (typeCount > 1) violations += "File has $typeCount top-level types (max 1): $relPath"
            }
        }
        if (violations.isNotEmpty()) throw GradleException("Layout verification failed:\n" + violations.joinToString("\n") { " - $it" })
    }
}

val verifyTestMirrorTask = tasks.register("verifyTestMirror") {
    group = "verification"
    description = "Verifies test folders mirror main folders for features"
    doLast {
        val rootPackage = "dev.android.dynamicisland.features"
        val allowList = setOf("api", "registry", "testing")
        val mainBase = file("src/main/kotlin/" + rootPackage.replace('.', '/'))
        val testBase = file("src/test/kotlin/" + rootPackage.replace('.', '/'))
        if (!mainBase.exists() || !testBase.exists()) return@doLast
        val mainDirs = mainBase.listFiles()?.filter { it.isDirectory }?.map { it.name }?.toSet() ?: emptySet()
        val testDirs = testBase.listFiles()?.filter { it.isDirectory }?.map { it.name }?.toSet() ?: emptySet()
        val violations = mutableListOf<String>()
        for (d in testDirs) if (d !in allowList && d !in mainDirs) violations += "Test folder '$d' has no matching main folder"
        for (d in mainDirs) if (d !in allowList && d !in testDirs) violations += "Main folder '$d' has no matching test folder"
        if (violations.isNotEmpty()) throw GradleException("Test mirror verification failed:\n" + violations.joinToString("\n") { " - $it" })
    }
}

tasks.named("check") { dependsOn(verifyLayoutTask, verifyTestMirrorTask) }
