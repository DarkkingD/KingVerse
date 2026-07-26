// core-network — client Ktor pour la façade réseau des extensions (02_Architecture.md §2,
// 06_Extensions.md §5). Fournit le seul point de sortie HTTP réel utilisé par
// HostSourceHttpClient (data-extension) — aucune extension n'a jamais d'accès réseau
// direct, uniquement via cette façade contrôlée (permission gating + rate limiting en
// amont, côté data-extension).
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
            implementation(libs.ktor.client.core)
            implementation(libs.koin.core)
        }
        val androidMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.ktor.client.cio)
            }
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
