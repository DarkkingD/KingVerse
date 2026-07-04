// core-network — client Ktor, intercepteurs (02_Architecture.md §2)
// Module réservé pour Phase 1+ (voir 13_Roadmap.md). Squelette Phase 0 : compile, vide.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
}

kotlin {
    jvmToolchain(21)

    jvm("desktop")
    androidTarget()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:core-common"))
            implementation(libs.ktor.client.core)
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.core.network"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
