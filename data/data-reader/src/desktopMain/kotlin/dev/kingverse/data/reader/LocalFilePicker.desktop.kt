package dev.kingverse.data.reader

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Sélecteur de fichier Desktop via `JFileChooser` (Swing). Contrairement à Android, le
 * chemin choisi est déjà un `java.io.File` classique : aucune copie vers un cache n'est
 * nécessaire, `LocalArchiveCodec`/`LocalPdfRenderer` (code commun JVM) le consomment
 * directement — voir le KDoc de [LocalFilePicker] dans `commonMain`.
 */
actual class LocalFilePicker {
    actual suspend fun pickFile(): PickedFile? = withContext(Dispatchers.IO) {
        var result: File? = null
        // JFileChooser doit s'exécuter sur l'Event Dispatch Thread Swing ; on bloque ce
        // thread IO jusqu'à la fermeture de la boîte de dialogue (comportement modal
        // standard d'un sélecteur de fichier, cohérent avec l'expérience utilisateur
        // attendue — l'appelant est déjà dans une coroutine, donc l'UI Compose reste fluide).
        SwingUtilities.invokeAndWait {
            val chooser = JFileChooser().apply {
                dialogTitle = "Importer un fichier local (CBZ/CBR/PDF)"
                fileFilter = FileNameExtensionFilter(
                    "Bandes dessinées et PDF (*.cbz, *.cbr, *.pdf)",
                    "cbz", "cbr", "pdf", "zip", "rar",
                )
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                result = chooser.selectedFile
            }
        }
        result?.let { PickedFile(path = it.absolutePath, displayName = it.name) }
    }
}
