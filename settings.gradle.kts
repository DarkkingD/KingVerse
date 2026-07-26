@file:Suppress("UnstableApiUsage")

rootProject.name = "KingVerse"

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

// --- Phase 0 : squelette du monorepo (voir docs/13_Roadmap.md §2) ---
include(":app-android")
include(":app-desktop")

include(":core:core-common")
include(":core:core-ui")
include(":core:core-network")
include(":core:core-database")

include(":domain:domain-library")
include(":domain:domain-reader")
include(":domain:domain-download")
include(":domain:domain-search")
include(":domain:domain-extension")

include(":data:data-library")
include(":data:data-reader")
include(":data:data-download")
include(":data:data-search")
include(":data:data-extension")

include(":feature:feature-library")
include(":feature:feature-reader")
include(":feature:feature-search")
include(":feature:feature-downloads")
include(":feature:feature-extensions")
include(":feature:feature-settings")

include(":extension-sdk")

// Template autonome pour développeurs tiers (06_Extensions.md §9) — voir son README pour
// la procédure complète. Destiné à être extrait dans son propre dépôt à terme ; vit ici
// pour l'instant pour rester compilable/testable facilement dans ce monorepo.
include(":templates:extension-template")
include(":templates:darkking1")