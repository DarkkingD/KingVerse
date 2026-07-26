// Module d'extension KingVerse "darkking1" — pack de 10 sources de scan FR.
// Adapté du template officiel (templates/extension-template). Ne dépend que
// d'extension-sdk (le contrat public), jamais du reste de l'app.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":extension-sdk"))

    // La plupart des sources de ce pack scrapent du HTML (thème Madara ou custom) :
    implementation("org.jsoup:jsoup:1.18.1")

    // Décommente si une des sources expose une vraie API JSON :
    // implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}

// Le manifeste par défaut (src/main/resources/META-INF/kingverse-extension.properties)
// est packagé automatiquement dans le jar, comme dans le template. Comme une seule
// classe peut être référencée par jar, `./gradlew :templates:darkking1:jar` seul ne
// produit qu'UNE source active (celle du fichier .properties actuellement en place).
// Pour compiler les 10 jars (un par source), voir scripts/build-all.ps1 ou build-all.sh
// à la racine de ce module.