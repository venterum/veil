import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version "2.4.0"
    id("org.jetbrains.compose") version "1.12.2"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.0"
}

group = "com.vntrum"
version = "0.1.0"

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
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("com.vntrum:veil-shared")
    testImplementation(kotlin("test"))
}

tasks.register<JavaExec>("screenshot") {
    group = "verification"
    description = "Render screens to build/screens for mockup comparison"
    dependsOn(tasks.named("classes"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.vntrum.veil.desktop.ScreenshotKt")
    workingDir = projectDir
}

compose.desktop {
    application {
        mainClass = "com.vntrum.veil.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.AppImage)
            packageName = "veil"
            packageVersion = "0.1.0"
        }
    }
}
