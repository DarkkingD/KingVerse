// Module data-reader — implémentation du moteur de lecture (04_Reader.md).
// Trois origines de pages : fixtures locales (Phase 1), fichiers CBZ/CBR/PDF importés,
// et extensions réelles via ExtensionRegistry (Phase 2, voir ReaderRepositoryImpl).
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
            implementation(project(":domain:domain-reader"))
            // ExtensionRegistry (chapitres/pages d'une extension réelle) — même pattern de
            // dépendance que data-search/data-library vers data-extension.
            implementation(project(":extension-sdk"))
            implementation(project(":data:data-extension"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
            // CBZ (java.util.zip, JDK standard) et CBR (junrar) : code JVM pur partagé
            // Android/Desktop, voir le KDoc de LocalArchiveCodec.
            implementation(libs.junrar)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.test)
            // Base SQLDelight en mémoire pour ReaderRepositoryImplTest — même pattern que
            // SearchRepositoryImplTest (data-search).
            implementation(libs.sqldelight.sqlite.driver)
        }
        val androidMain by getting {
            dependencies {
                // ActivityResultLauncher (SAF) reste dans app-android/MainActivity.kt ;
                // ce module n'a besoin que du SDK Android standard (Uri, ContentResolver,
                // PdfRenderer), déjà fourni par le plugin androidLibrary.
            }
        }
        val desktopMain by getting {
            dependencies {
                // Rendu PDF Desktop : aucun équivalent JDK à android.graphics.pdf.PdfRenderer,
                // voir le KDoc de LocalPdfRenderer.
                implementation(libs.pdfbox)
            }
        }
    }
}

android {
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    namespace = "dev.kingverse.data.reader"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
}
