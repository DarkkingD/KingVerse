# Template d'extension KingVerse — manuel d'installation

Ce module est un point de départ complet pour écrire ta propre extension KingVerse
(source de contenu). Il compile tel quel (les `TODO()` empêchent juste de vraiment
récupérer du contenu tant que tu ne les as pas remplis).

## 1. Prérequis

 
- JDK 21 (déjà utilisé par le reste du projet).

## 2. Adapter le code

1. Renomme le package `dev.kingverse.extensiontemplate` en quelque chose à toi
   (ex. `com.exemple.masource`) — renomme aussi le dossier
   `src/main/kotlin/dev/kingverse/extensiontemplate/`.
2. Renomme `TemplateContentSource.kt` et la classe `TemplateContentSource` comme tu veux.
3. Remplace `id`, `name`, `language` dans la classe.
4. Remplace les 4 URLs `https://TON-API.example/...` par les vraies.
5. Remplis les 4 fonctions `parseXxx(...)` (actuellement des `TODO()`) selon le format
   réel des réponses de ta source (JSON le plus souvent — ajoute
   `kotlinx-serialization-json` ou `org.json:json` en dépendance si besoin, ou
   `org.jsoup:jsoup` si tu dois parser du HTML).
6. **Mets à jour `src/main/resources/META-INF/kingverse-extension.properties`** pour que
   `id`/`name`/`contentSourceClass` correspondent à ce que tu as choisi aux étapes 1-3.
   C'est ce fichier que l'app lit pour savoir quelle classe charger.

## 3. Compiler en `.jar`

Depuis la racine du monorepo KingVerse :

```bash
./gradlew :templates:extension-template:jar
```

Le fichier produit est dans `templates/extension-template/build/libs/extension-template.jar`
(vérifié : contient bien ta classe compilée et `META-INF/kingverse-extension.properties`).

## 4. Installer dans l'app

### Desktop

1. Lance l'app Desktop : `./gradlew :app-desktop:run`
2. Écran **Extensions** → bouton **"Depuis un fichier"** en haut à droite.
3. Sélectionne le `.jar` généré à l'étape 3 (`extension-template.jar`).
4. Si tout est correct, ton extension apparaît dans la liste des extensions installées,
   active. Elle est ensuite utilisable depuis l'écran Recherche comme n'importe quelle
   autre source. Reste installée d'une session à l'autre.

### Android

ART (le runtime Android) n'exécute jamais de `.class` JVM classiques comme le jar produit
à l'étape 3 — il exige du bytecode **DEX**. Une tâche Gradle dédiée s'en charge :

```bash
./gradlew :templates:extension-template:dexJar
```

Ça invoque `d8` (l'outil de dexation du SDK Android, le même que l'Android Gradle Plugin
utilise en interne) sur tes classes compilées, puis reconstruit un jar contenant
`classes.dex` + le même manifeste. Produit dans
`templates/extension-template/build/libs/extension-template-android.jar`.

Prérequis : un SDK Android installé avec au moins une version des Build Tools (déjà le
cas si tu peux compiler `app-android`) — la tâche le localise automatiquement via
`local.properties` (`sdk.dir`) ou la variable d'environnement `ANDROID_HOME`.

Ensuite, même procédure que Desktop :
1. Lance l'app sur un appareil/émulateur.
2. Écran **Extensions** → **"Depuis un fichier"**.
3. Sélectionne `extension-template-android.jar` (**pas** le jar de l'étape 3, celui-là
   ne contient que du bytecode `.class` non exécutable par ART).

Le fichier choisi est copié dans le stockage interne de l'app (`filesDir/extensions/`) :
il reste installé même en fermant/rouvrant l'app, contrairement au fichier original que
tu peux supprimer de ton téléphone après l'installation.

## 5. Dépannage

| Erreur affichée | Cause probable |
|---|---|
| "META-INF/kingverse-extension.properties manquant ou incomplet" | Le fichier n'a pas été inclus dans le jar (vérifie `build/libs/*.jar` avec un outil zip), ou une des clés obligatoires (`id`/`name`/`apiVersion`/`contentSourceClass`) est absente. |
| "Échec du chargement de l'extension : ..." (avec un nom de classe) | `contentSourceClass` ne correspond pas exactement au chemin complet de ta classe (package + nom), ou le constructeur n'a pas la signature `(SourceHttpClient)` exacte. |
| "Version d'API incompatible avec le host" | `apiVersion` dans le `.properties` ne correspond pas à la version supportée par l'app (actuellement `3`). |
| (Android) même erreur "manifeste manquant ou incomplet", ou l'app ne réagit pas au choix du fichier | Tu as sélectionné le jar de l'étape 3 (`.class` bruts) au lieu de celui produit par `dexJar` (`extension-template-android.jar`, avec `classes.dex`). |
| (Android) "SDK Android introuvable" en lançant `dexJar` | `local.properties` (racine du monorepo) ne contient pas `sdk.dir`, et `ANDROID_HOME` n'est pas définie. |

## 6. Rappel important

Ce template ne contient et ne doit jamais contenir de logique ciblant un site de scan/
scanlation précis (piratage de contenu sous droit d'auteur) — voir `00_Vision.md` §8 du
cahier des charges du projet hôte. Utilise une source dont tu as légitimement le droit
d'accéder au contenu.
