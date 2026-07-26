// Module data-extension — sandbox, registre et chargement des extensions (06_Extensions.md).
// Seul module autorisé à manipuler une instance ContentSource en mémoire.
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
            implementation(project(":core:core-network"))
            implementation(project(":extension-sdk"))
            implementation(project(":domain:domain-extension"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.test)
            // Base SQLDelight en mémoire pour tester ExtensionCatalogRepositoryImpl de bout
            // en bout (même pattern que data-search/SearchRepositoryImplTest).
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.data.extension"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
