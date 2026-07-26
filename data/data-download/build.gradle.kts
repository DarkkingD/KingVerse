// Module data-download — implémentation du système de téléchargement (05_Downloads.md).
// WorkManager (Android) assure la survie des téléchargements à la fermeture/mise en
// arrière-plan de l'app ; Desktop n'a pas d'équivalent nécessaire (pas de cycle de vie
// de processus géré par un OS mobile) et garde le seul worker en coroutines.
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
        val androidMain by getting {
            dependencies {
                implementation(libs.androidx.work.runtime.ktx)
            }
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
