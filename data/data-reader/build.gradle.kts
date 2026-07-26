// Module data-reader — implémentation du moteur de lecture (04_Reader.md).
// Phase 1 (13_Roadmap.md §3) : source de pages par fixtures locales uniquement,
// aucune extension réelle branchée avant Phase 2.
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
