// A build of its own, so the Android build (and F-Droid) never sees the desktop app.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        // Versions shared with Android come from the Android catalog.
        create("libs") { from(files("../gradle/libs.versions.toml")) }
        create("desktopLibs") { from(files("gradle/desktop.versions.toml")) }
    }
}

rootProject.name = "mewori-desktop"
