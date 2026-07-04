package dev.kingverse.core.common

/**
 * Wrapper d'erreur typé utilisé dans tout le projet KingVerse.
 *
 * Conformément à 02_Architecture.md §8 et 12_Coding_Standards.md §4 : aucune exception
 * non gérée ne doit remonter jusqu'à l'UI. Tout point d'entrée public d'un UseCase ou
 * d'un Repository retourne un [KvResult] plutôt que de lancer une exception.
 */
sealed interface KvResult<out T> {

    /** Opération réussie, porte la valeur produite. */
    data class Success<T>(val value: T) : KvResult<T>

    /** Opération échouée, porte une [KvError] typée et catégorisée. */
    data class Failure(val error: KvError) : KvResult<Nothing>
}

/**
 * Catégories d'erreurs métier reconnues par l'application.
 * Chaque catégorie correspond à une stratégie de présentation et de retry différente
 * côté UI (voir 02_Architecture.md §8).
 */
sealed interface KvError {
    val message: String
    val cause: Throwable?

    data class NetworkError(
        override val message: String,
        override val cause: Throwable? = null,
    ) : KvError

    data class ExtensionError(
        override val message: String,
        val extensionId: String,
        override val cause: Throwable? = null,
    ) : KvError

    data class StorageError(
        override val message: String,
        override val cause: Throwable? = null,
    ) : KvError

    data class ParsingError(
        override val message: String,
        override val cause: Throwable? = null,
    ) : KvError

    data class Unknown(
        override val message: String,
        override val cause: Throwable? = null,
    ) : KvError
}

/** Exécute [block] et capture toute exception dans un [KvResult.Failure] typé en [KvError.Unknown]. */
inline fun <T> kvResultOf(block: () -> T): KvResult<T> =
    try {
        KvResult.Success(block())
    } catch (t: Throwable) {
        KvResult.Failure(KvError.Unknown(message = t.message ?: "Unknown error", cause = t))
    }

/** Transforme la valeur de succès sans toucher à l'échec. */
inline fun <T, R> KvResult<T>.map(transform: (T) -> R): KvResult<R> = when (this) {
    is KvResult.Success -> KvResult.Success(transform(value))
    is KvResult.Failure -> this
}

/** Retourne la valeur en cas de succès, ou [default] en cas d'échec. */
fun <T> KvResult<T>.getOrDefault(default: T): T = when (this) {
    is KvResult.Success -> value
    is KvResult.Failure -> default
}
