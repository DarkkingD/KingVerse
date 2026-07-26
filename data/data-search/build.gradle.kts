// data-search — implémentation recherche/agrégation multi-sources (01_PRD.md §3.3).
// Dépend de data-extension : seul module autorisé à détenir une instance ContentSource
// vivante (ExtensionRegistry) — voir le KDoc de SearchRepositoryImpl.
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
            implementation(project(":extension-sdk"))
            implementation(project(":domain:domain-extension"))
            implementation(project(":domain:domain-search"))
            implementation(project(":data:data-extension"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.test)
            // Base SQLDelight en mémoire pour tester SearchRepositoryImpl de bout en bout
            // (historique de recherche compris) sans double de test pour KingVerseDatabase —
            // même driver JVM que DatabaseDriverFactory.desktop.kt, utilisable directement en
            // commonTest puisque ce projet ne cible que des plateformes JVM (Android + Desktop).
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.data.search"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
