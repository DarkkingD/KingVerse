// Module data-library — implémentation concrète du contrat domain-library.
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
            implementation(project(":domain:domain-library"))
            // ExtensionRegistry (RegistryExtensionGateway) — même pattern de dépendance
            // que data-search vers data-extension, seul module autorisé à détenir une
            // instance ContentSource vivante.
            implementation(project(":extension-sdk"))
            implementation(project(":data:data-extension"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.data.library"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
