# Règles R8 pour le build de release de KingVerse.
#
# Le projet n'utilise ni réflexion runtime lourde ni framework à annotations
# (pas de Retrofit/Gson/Moshi/Room/Dagger) : la base fournie par
# proguard-android-optimize.txt couvre l'essentiel. Koin (DI) et Jetpack Compose
# n'exigent pas de règle spécifique ici — Koin résout ses dépendances via des
# lambdas Kotlin explicites (pas de scan de classpath), et les artefacts Compose
# Multiplatform embarquent déjà leurs propres consumer-rules.pro.

# junrar (lecture CBR, voir data-reader/LocalArchiveCodec.kt) : bibliothèque tierce
# jamais auditée pour sa compatibilité R8 dans ce projet — gardée intégralement par
# prudence plutôt que de risquer une NoSuchMethodError non reproductible sans un
# device réel pour tester l'ouverture d'une archive RAR en build de release.
-keep class com.github.junrar.** { *; }
-dontwarn com.github.junrar.**

# junrar dépend en transitif de slf4j-api pour un logging optionnel, sans binding
# concret sur le classpath (aucune dépendance logback/slf4j-nop ajoutée — inutile,
# aucun log n'est consommé) : slf4j gère lui-même ce cas en retombant sur un logger
# NOP au runtime, mais R8 échoue sinon en "Missing class" faute de pouvoir vérifier
# cette branche statiquement (trouvé via un vrai ./gradlew assembleRelease : le seul
# moyen de détecter ce type d'erreur, invisible à la compilation Kotlin).
-dontwarn org.slf4j.**

# Enums persistés par nom littéral en base (les *LocalDataSource stockent `.name`
# et relisent via `.valueOf(String)` — ExtensionStatus, ReadingMode, DownloadStatus,
# AppThemeMode, etc.). R8 ne renomme pas les constantes d'enum par défaut, mais
# cette règle le garantit explicitement plutôt que de compter sur un comportement
# implicite invérifiable sans device réel.
-keepclassmembers enum dev.kingverse.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
