// Module domain-extension — UseCases de gestion des extensions (06_Extensions.md).
// 100% Kotlin pur. Dépend de extension-sdk pour le type Permission (contrat partagé avec
// les extensions elles-mêmes), jamais de data-extension (respect du sens des dépendances,
// 02_Architecture.md §2).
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
            implementation(project(":extension-sdk"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.domain.extension"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
