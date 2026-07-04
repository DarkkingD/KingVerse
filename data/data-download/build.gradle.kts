// Module data-download — implémentation du système de téléchargement (05_Downloads.md).
// Phase 1 (13_Roadmap.md §3) : worker basique en coroutines, persistance SQLDelight.
// WorkManager (Android) et l'isolation par processus (Desktop) sont des renforcements
// de robustesse prévus en Phase 3/4 (voir 13_Roadmap.md §5-6), pas requis pour le MVP.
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
            implementation(project(":core:core-database"))
            implementation(project(":domain:domain-download"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.data.download"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
