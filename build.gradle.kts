buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // The shrinker that ships with the Android plugin can break very large screens in release builds.
        classpath("com.android.tools:r8:9.5.39")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.21" apply false
    id("com.google.devtools.ksp") version "2.3.14" apply false
}
