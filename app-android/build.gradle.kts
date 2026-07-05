// app-android — point d'entrée Android (02_Architecture.md §2).
//
// IMPORTANT (audit sourceSets) : ce module N'EST PAS un module Kotlin Multiplatform.
// Convention officielle (kotlinlang.org, "Recommended Kotlin Multiplatform project
// structure") : le module d'application finale (Android, Desktop...) est un module
// à plateforme unique qui *dépend* des modules KMP partagés comme de simples
// librairies ; seuls les modules partagés (core-*, domain-*, data-*, feature-*)
// déclarent `androidTarget()`. Utiliser `androidTarget()` ici imposerait la
// convention de dossier `src/androidMain/...` alors que le module suit à juste
// titre la convention Android classique `src/main/...`.
plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "dev.kingverse.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.kingverse.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-phase0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":core:core-common"))
    implementation(project(":core:core-ui"))
    implementation(project(":core:core-database"))
    implementation(project(":domain:domain-library"))
    implementation(project(":data:data-library"))
    implementation(project(":feature:feature-library"))
    implementation(project(":domain:domain-reader"))
    implementation(project(":data:data-reader"))
    implementation(project(":feature:feature-reader"))
    implementation(project(":extension-sdk"))
    implementation(project(":domain:domain-extension"))
    implementation(project(":data:data-extension"))
    implementation(project(":feature:feature-extensions"))
    implementation(project(":domain:domain-download"))
    implementation(project(":data:data-download"))
    implementation(project(":feature:feature-downloads"))
    implementation(project(":feature:feature-settings"))

    implementation(compose.runtime)
    implementation(compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.core)
    implementation(libs.koin.compose)
}
