// Pure Kotlin/JVM code shared by the Android app (veil/) and the Linux
// frontends (veil-daemon consumers). Must stay free of android.* imports.
plugins {
    kotlin("jvm") version "2.5.0"
    `java-library`
}

group = "com.vntrum"
version = "1.0.0"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    api("com.google.code.gson:gson:2.13.2")
    testImplementation(kotlin("test"))
}
