plugins {
    id("com.android.application")
}

android {
    compileSdk = 37
    defaultConfig {
        minSdk = 35
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

val verifyLayoutTask = tasks.register("verifyLayout") {
    group = "verification"
    description = "Verifies source file layout rules for ${project.name}"
    doLast {
        val rootPackage = project.findProperty("dynamicisland.rootPackage")?.toString()
            ?: "dev.android.dynamicisland.${project.name.replace("-", "")}"
        val banned = setOf("util", "utils", "helpers", "misc", "base")
        val sourceRoots = listOf(file("src/main/kotlin"), file("src/test/kotlin"))
        val violations = mutableListOf<String>()
        val typeDeclRegex = Regex("^(?:(?:public|internal|private|protected|open|abstract|final|data|sealed|value|annotation)\\s+)*(class|interface|object|enum)\\b")
        for (root in sourceRoots) {
            if (!root.exists()) continue
            val ktFiles = root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            ktFiles.groupBy { it.parentFile }.forEach { (dir, files) ->
                if (files.size > 8) {
                    violations += "Folder has ${files.size} source files (max 8): ${dir.relativeTo(root)}"
                }
            }
            for (f in ktFiles) {
                val rel = f.relativeTo(root)
                val relPath = rel.path.replace('\\', '/')
                val parentRel = (rel.parent ?: "").replace('\\', '/')
                parentRel.split('/').filter { it.isNotEmpty() }.forEach { part ->
                    if (part.lowercase() in banned) {
                        violations += "Banned folder name '$part' in $relPath"
                    }
                }
                val declaredPkg = f.readLines()
                    .firstOrNull { it.trim().startsWith("package ") }
                    ?.trim()?.removePrefix("package ")?.trim()?.removeSuffix(";") ?: ""
                val expectedPkg = if (parentRel.isEmpty()) "" else parentRel.replace('/', '.')
                if (expectedPkg == rootPackage) {
                    violations += "File in module root package: $relPath"
                }
                if (expectedPkg.isNotEmpty() && declaredPkg != expectedPkg) {
                    violations += "Package mismatch in $relPath: declared '$declaredPkg', expected '$expectedPkg'"
                }
                val typeCount = f.readLines().count { line ->
                    line == line.trimStart() && typeDeclRegex.containsMatchIn(line)
                }
                if (typeCount > 1) {
                    violations += "File has $typeCount top-level types (max 1): $relPath"
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("Layout verification failed:\n" + violations.joinToString("\n") { " - $it" })
        }
    }
}

afterEvaluate {
    tasks.named("check").configure { dependsOn(verifyLayoutTask) }
}
