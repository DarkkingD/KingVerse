// app-desktop — point d'entrée Desktop (Windows/Linux/macOS) via Compose Desktop.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)

    jvm("desktop")

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(project(":core:core-common"))
                implementation(project(":core:core-ui"))
                implementation(project(":core:core-database"))
                implementation(project(":core:core-network"))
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
                implementation(project(":domain:domain-search"))
                implementation(project(":data:data-search"))
                implementation(project(":feature:feature-search"))
                implementation(compose.desktop.currentOs)
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.ui)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(libs.koin.core)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "dev.kingverse.desktop.MainKt"
        nativeDistributions {
            packageName = "KingVerse"
            packageVersion = "0.1.0"
        }
    }
}
