package dev.kingverse.darkking1.models

/**
 * Ce fichier regroupe les modèles "bruts" internes au parsing — c'est-à-dire les
 * DTO qui reflètent le format exact renvoyé par une source (JSON d'une API interne,
 * fragment HTML, etc.), AVANT conversion vers les modèles publics de extension-sdk
 * (SeriesRef, ChapterRef, PageRef, SeriesDetail...).
 *
 * La plupart des sources de darkking1 (thème Madara / HTML) n'ont pas besoin de
 * modèles ici : MadaraHtmlParser lit le HTML directement avec Jsoup. Ce fichier
 * sert surtout si une des sources expose une vraie API JSON (ex. via kotlinx.serialization
 * ou org.json) — auquel cas, ajoute tes data class ici, par exemple :
 *
 * @Serializable
 * data class RawSearchResponse(
 *     val results: List<RawSeriesItem>,
 *     val hasNextPage: Boolean,
 * )
 *
 * @Serializable
 * data class RawSeriesItem(
 *     val id: String,
 *     val title: String,
 *     val cover: String? = null,
 * )
 *
 * N'oublie pas d'ajouter la dépendance kotlinx-serialization-json dans build.gradle.kts
 * si tu utilises l'annotation @Serializable (voir le commentaire dans ce fichier).
 */
