package dev.kingverse.core.common

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Fournisseur de dispatchers injectable. Jamais de `Dispatchers.IO` codé en dur dans une
 * couche domain/data (voir 02_Architecture.md §7) : on injecte cette interface pour
 * permettre la substitution par un dispatcher de test déterministe.
 */
interface DispatcherProvider {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}
