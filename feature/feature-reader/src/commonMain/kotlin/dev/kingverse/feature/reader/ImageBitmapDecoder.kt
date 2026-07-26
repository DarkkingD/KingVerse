package dev.kingverse.feature.reader

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Décodage d'octets image (PNG/JPEG déjà encodés par `data-reader`) en [ImageBitmap]
 * Compose — seul point du projet où le type `ImageBitmap` (dépendance Compose) rencontre
 * des octets bruts, volontairement isolé ici plutôt que dans `data-reader` qui ne connaît
 * aucun type d'UI (02_Architecture.md §10).
 *
 * `expect/actual` car le décodage bitmap natif diffère par plateforme : `BitmapFactory`
 * sur Android, Skia sur Desktop (toutes deux fournies par la plateforme/Compose
 * Multiplatform, aucune dépendance supplémentaire nécessaire).
 */
expect fun decodeToImageBitmap(bytes: ByteArray): ImageBitmap?
