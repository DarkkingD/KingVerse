package dev.kingverse.darkking1

import dev.kingverse.darkking1.sources.AnteikuScansSource
import dev.kingverse.darkking1.sources.AsuraScansSource
import dev.kingverse.darkking1.sources.MangasOriginesSource
import dev.kingverse.darkking1.sources.PhenixScansSource
import dev.kingverse.darkking1.sources.RaijinScansSource
import dev.kingverse.darkking1.sources.RimuScanSource
import dev.kingverse.darkking1.sources.ScanMangaSource
import dev.kingverse.darkking1.sources.ShadowScanSource
import dev.kingverse.darkking1.sources.SolarisScansSource
import dev.kingverse.darkking1.sources.SushiScanSource
import dev.kingverse.extensionsdk.ContentSource
import dev.kingverse.extensionsdk.SourceHttpClient

/**
 * darkking1 — pack de 10 sources KingVerse pour des sites de scan francophones.
 *
 * ⚠️ IMPORTANT — limite du SDK actuel (voir README de ce module) :
 * `kingverse-extension.properties` ne référence qu'UN SEUL `contentSourceClass`.
 * Un jar KingVerse = une source active. Ce registre ne remplace donc pas le
 * mécanisme d'installation habituel : il sert (1) de référence centrale pour
 * savoir quelles classes/ids existent dans ce module, et (2) de point d'entrée
 * pratique pour des tests locaux (voir main() ci-dessous) ou pour un futur
 * loader multi-sources côté app, si un jour le host le supporte.
 *
 * Pour produire un .jar utilisable par source, voir scripts/build-all.sh à la
 * racine du module : il compile 10 jars, un par source, en réutilisant chacun
 * le fichier properties correspondant dans src/main/resources/META-INF/properties/.
 */
object Darkking1Extension {

    /** Une entrée par source du pack, dans le même ordre que sources/. */
    val registry: List<SourceEntry> = listOf(
        SourceEntry("scan-manga", "ScanManga", ScanMangaSource::class.java),
        SourceEntry("mangas-origines", "Mangas Origines", MangasOriginesSource::class.java),
        SourceEntry("rimu-scan", "RimuScan", RimuScanSource::class.java),
        SourceEntry("raijin-scans", "Raijin Scans", RaijinScansSource::class.java),
        SourceEntry("solaris-scans", "Solaris Scans", SolarisScansSource::class.java),
        SourceEntry("anteiku-scans", "Anteiku Scans", AnteikuScansSource::class.java),
        SourceEntry("shadow-scan", "ShadowScan", ShadowScanSource::class.java),
        SourceEntry("asura-scans", "AsuraScans", AsuraScansSource::class.java),
        SourceEntry("sushi-scan", "SushiScan", SushiScanSource::class.java),
        SourceEntry("phenix-scans", "Phenix Scans", PhenixScansSource::class.java),
    )

    /** Instancie une source du pack par son id, pour des tests manuels. */
    fun create(id: String, httpClient: SourceHttpClient): ContentSource {
        val entry = registry.firstOrNull { it.id == id }
            ?: error("Source inconnue dans darkking1 : $id (ids valides : ${registry.map { it.id }})")
        val constructor = entry.sourceClass.getConstructor(SourceHttpClient::class.java)
        return constructor.newInstance(httpClient)
    }

    data class SourceEntry(
        val id: String,
        val displayName: String,
        val sourceClass: Class<out ContentSource>,
    )
}
