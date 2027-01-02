import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// The desktop app compiles the Android app's own model, database and repository
// files. Nothing is duplicated: a change made for Android reaches desktop too.
// Android types those files mention are provided by compat/Stubs.kt.
val appJava = "../app/src/main/java"
val appRes = file("../app/src/main/res")

val sharedAppSources = tasks.register<Sync>("sharedAppSources") {
    from(appJava) {
        include("com/mewori/app/domain/**")
        include("com/mewori/app/data/repository/**")
        include("com/mewori/app/data/local/db/MeworiDatabase.kt")
        include("com/mewori/app/data/local/db/dao/**")
        include("com/mewori/app/data/local/db/entity/**")
        include("com/mewori/app/data/local/datastore/**")
        include("com/mewori/app/core/util/CalendarGridBuilder.kt")
        include("com/mewori/app/core/util/HabitStatsCalculator.kt")
        include("com/mewori/app/core/util/StrokeHitTest.kt")
        include("com/mewori/app/core/util/SolarHijriDate.kt")
    }
    into(layout.buildDirectory.dir("shared-app-sources"))
}

// Stand-in for Android's generated R class, built from the references in the shared files.
val generateR = tasks.register("generateR") {
    val sources = sharedAppSources.map { it.destinationDir }
    val outDir = layout.buildDirectory.dir("generated-r")
    inputs.dir(sources)
    outputs.dir(outDir)
    doLast {
        val refs = sortedMapOf<String, java.util.SortedSet<String>>()
        sources.get().walk().filter { it.extension == "kt" }.forEach { f ->
            Regex("""\bR\.(string|drawable|mipmap|plurals|raw)\.(\w+)""").findAll(f.readText()).forEach {
                refs.getOrPut(it.groupValues[1]) { sortedSetOf() }.add(it.groupValues[2])
            }
        }
        var id = 0
        val text = buildString {
            appendLine("package com.mewori.app")
            appendLine()
            appendLine("object R {")
            refs.forEach { (type, names) ->
                appendLine("    object $type {")
                names.forEach { appendLine("        const val $it: Int = ${++id}") }
                appendLine("    }")
            }
            appendLine("}")
            appendLine()
            listOf("string", "drawable").forEach { type ->
                appendLine("val ${type}Names: Map<Int, String> = buildMap {")
                refs[type].orEmpty().forEach { appendLine("    put(R.$type.$it, \"$it\")") }
                appendLine("}")
            }
        }
        outDir.get().file("R.kt").asFile.writeText(text)
    }
}

kotlin.sourceSets.main {
    kotlin.srcDir(sharedAppSources)
    kotlin.srcDir(generateR)
}

// Reuse the Android translations and stickers.
tasks.processResources {
    from(appRes) {
        include("values*/strings.xml")
        into("i18n")
    }
    from(appRes) {
        include("drawable/sticker_*.xml")
        into("stickers")
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    // Tao windowing backend: talks to Wayland directly, without AWT/X11.
    implementation(libs.nucleus.application)
    implementation(libs.nucleus.window.core)
    implementation(libs.nucleus.window.tao)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.javax.inject)
}

application {
    mainClass = "com.mewori.desktop.MainKt"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

// A runnable folder: build/portable/mewori. Jar names are prefixed because two
// different artifacts share a file name, which breaks the stock installDist.
tasks.register<Sync>("portable") {
    into(layout.buildDirectory.dir("portable"))
    from("packaging")
    into("lib") {
        from(tasks.jar)
        from(configurations.runtimeClasspath) {
            eachFile { name = "${file.parentFile.name}-$name" }
        }
    }
}
