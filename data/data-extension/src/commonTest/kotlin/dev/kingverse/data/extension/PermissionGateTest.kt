package dev.kingverse.data.extension

import dev.kingverse.extensionsdk.Permission
import kotlin.test.Test
import kotlin.test.assertFailsWith

/** Vérifie l'application stricte du permission gating (06_Extensions.md §4.2). */
class PermissionGateTest {

    @Test
    fun `allows a declared permission`() {
        val gate = PermissionGate(mapOf("ext-1" to setOf(Permission.NETWORK)))

        gate.check("ext-1", Permission.NETWORK) // ne doit pas lever d'exception
    }

    @Test
    fun `throws when permission was not declared`() {
        val gate = PermissionGate(mapOf("ext-1" to setOf(Permission.STORAGE_CACHE_ONLY)))

        assertFailsWith<PermissionViolationException> {
            gate.check("ext-1", Permission.NETWORK)
        }
    }

    @Test
    fun `throws for an unknown extension id`() {
        val gate = PermissionGate(emptyMap())

        assertFailsWith<PermissionViolationException> {
            gate.check("unknown-ext", Permission.NETWORK)
        }
    }
}
