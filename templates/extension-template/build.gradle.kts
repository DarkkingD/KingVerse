import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Template d'extension KingVerse (06_Extensions.md §9) — module autonome, à copier/adapter
// pour créer ta propre extension. Ne dépend que d'extension-sdk (le contrat public),
// jamais du reste de l'app (feature-*, data-*, domain-*) : une extension ne fait jamais
// confiance à l'app hôte pour autre chose que le SourceHttpClient qu'elle lui injecte.
plugins {
    // Pas de version explicite ici : le plugin Kotlin est déjà résolu ailleurs dans le
    // monorepo (autres modules, même artefact kotlin-gradle-plugin) — en redemander une
    // version via le catalogue de versions provoque un conflit ("plugin already on the
    // classpath with an unknown version"), trouvé par un vrai ./gradlew.
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":extension-sdk"))

    // Décommente si tu dois parser du HTML plutôt qu'une API JSON :
    // implementation("org.jsoup:jsoup:1.18.1")
}

// Le manifeste (src/main/resources/META-INF/kingverse-extension.properties) est packagé
// automatiquement dans le jar par la convention standard du plugin Kotlin/JVM — rien à
// ajouter ici, `./gradlew :templates:extension-template:jar` suffit (utilisable tel quel
// par DesktopManualExtensionLoader).
//
// Android exige du bytecode DEX (ART n'exécute jamais de .class JVM classiques) : la
// tâche ci-dessous convertit les .class compilés via `d8` (Android SDK Build Tools,
// le même outil que celui utilisé en interne par l'Android Gradle Plugin) et reconstruit
// un jar contenant `classes.dex` + le même manifeste — utilisable par
// AndroidManualExtensionLoader via "Depuis un fichier" dans l'écran Extensions.
//
// Seules LES CLASSES DE CE MODULE sont dexées, jamais ses dépendances (extension-sdk,
// kotlin-stdlib, kotlinx-coroutines) : l'app hôte les fournit déjà au runtime via le
// classloader parent passé à DexClassLoader — inutile de les dupliquer.
val dexJar by tasks.registering {
    dependsOn(tasks.named("compileKotlin"))
    group = "build"
    description = "Produit un .jar dexé (classes.dex), installable via 'Depuis un fichier' sur Android."

    val classesDir = layout.buildDirectory.dir("classes/kotlin/main")
    val dexOutputDir = layout.buildDirectory.dir("dex")
    val manifestFile = layout.projectDirectory.file("src/main/resources/META-INF/kingverse-extension.properties")
    val outputJar = layout.buildDirectory.file("libs/${project.name}-android.jar")

    inputs.dir(classesDir)
    inputs.file(manifestFile)
    outputs.file(outputJar)

    doLast {
        val d8 = locateD8()
        val classFiles = classesDir.get().asFile.walkTopDown().filter { it.isFile && it.extension == "class" }.toList()
        check(classFiles.isNotEmpty()) { "Aucune classe compilée trouvée dans $classesDir — lance d'abord compileKotlin." }

        val dexDir = dexOutputDir.get().asFile.apply {
            deleteRecursively()
            mkdirs()
        }
        project.exec {
            commandLine(
                listOf(d8.absolutePath, "--min-api", "26", "--output", dexDir.absolutePath) +
                    classFiles.map { it.absolutePath },
            )
        }

        val dexFile = File(dexDir, "classes.dex")
        check(dexFile.exists()) { "d8 n'a produit aucun classes.dex dans $dexDir." }
        check(manifestFile.asFile.exists()) { "Manifeste manquant : $manifestFile" }

        val outFile = outputJar.get().asFile.apply { parentFile.mkdirs() }
        ZipOutputStream(outFile.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("classes.dex"))
            dexFile.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("META-INF/kingverse-extension.properties"))
            manifestFile.asFile.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        logger.lifecycle("Jar Android (dexé) généré : ${outFile.absolutePath}")
    }
}

/** Localise `d8` depuis local.properties (sdk.dir) ou les variables d'environnement standard. */
fun locateD8(): File {
    val localPropertiesFile = rootProject.file("local.properties")
    val sdkDir = if (localPropertiesFile.exists()) {
        val props = Properties().apply { localPropertiesFile.inputStream().use { load(it) } }
        props.getProperty("sdk.dir")
    } else {
        null
    } ?: System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
        ?: error(
            "SDK Android introuvable : renseigne sdk.dir dans local.properties (à la racine du " +
                "monorepo) ou définis la variable d'environnement ANDROID_HOME.",
        )

    val buildToolsDir = File(sdkDir, "build-tools")
    val versionDir = buildToolsDir.listFiles { f -> f.isDirectory }
        ?.maxByOrNull { it.name }
        ?: error("Aucun dossier trouvé dans $buildToolsDir — installe au moins une version des Android SDK Build-Tools.")

    val isWindows = System.getProperty("os.name").lowercase().contains("windows")
    val d8 = File(versionDir, if (isWindows) "d8.bat" else "d8")
    check(d8.exists()) { "d8 introuvable à $d8 — build-tools ${versionDir.name} semble incomplet." }
    return d8
}
