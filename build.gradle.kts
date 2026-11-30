// Top-level build file. AGP 9 ships built-in Kotlin support, so only the
// Android plugin and the Compose compiler plugin are declared here.
plugins {
    id("com.android.application") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
