// Module extension-sdk — contrat public destiné aux développeurs d'extensions tierces
// (06_Extensions.md §3, §9). 100% Kotlin pur, publié séparément du reste de l'app à terme
// (voir §9 : "Projet template Gradle" distinct pour les développeurs tiers).
//
// RÈGLE NON NÉGOCIABLE : ce module ne contient et ne doit jamais contenir de source de
// contenu concrète, d'URL de site tiers, ni de logique de scraping ciblé — uniquement le
// contrat d'interface (06_Extensions.md, préambule).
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
            // Aucune dépendance vers core-*/domain-*/data-* : le SDK doit rester
            // compilable indépendamment du reste du monorepo (isolation, §4.3).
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
    namespace = "dev.kingverse.extensionsdk"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
