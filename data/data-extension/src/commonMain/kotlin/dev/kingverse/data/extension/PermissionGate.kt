package dev.kingverse.data.extension

import dev.kingverse.extensionsdk.Permission

/** Levée lorsqu'une extension tente une opération sans avoir déclaré la permission requise. */
class PermissionViolationException(val extensionId: String, val required: Permission) :
    Exception("Extension '$extensionId' used '$required' without declaring it in its manifest")

/**
 * Vérifie, avant chaque appel sensible, que l'extension a bien déclaré la permission
 * requise (06_Extensions.md §4.2 : *"Toute permission non déclarée et utilisée déclenche
 * une exception immédiate et la désactivation automatique de l'extension"*).
 *
 * Composant volontairement séparé de `ExtensionRegistry` pour rester unitairement
 * testable sans dépendance à SQLDelight ni à une vraie extension.
 */
class PermissionGate(private val declaredPermissions: Map<String, Set<Permission>>) {

    /** @throws PermissionViolationException si [required] n'a pas été déclarée par [extensionId]. */
    fun check(extensionId: String, required: Permission) {
        val declared = declaredPermissions[extensionId] ?: emptySet()
        if (required !in declared) {
            throw PermissionViolationException(extensionId, required)
        }
    }
}
