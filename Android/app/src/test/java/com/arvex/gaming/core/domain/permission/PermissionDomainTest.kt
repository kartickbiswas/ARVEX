package com.arvex.gaming.core.domain.permission

import com.arvex.gaming.core.domain.capability.CapabilitySupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionDomainTest {

    @Test
    fun `permission identifiers are unique and the catalog covers every id`() {
        assertEquals(PermissionId.entries.size, PermissionId.entries.toSet().size)
        assertEquals(PermissionId.entries.toSet(), PermissionCatalog.all.map { it.id }.toSet())
        assertEquals(PermissionId.entries.size, PermissionCatalog.all.size)
    }

    @Test
    fun `every descriptor is complete and optional`() {
        for (descriptor in PermissionCatalog.all) {
            assertEquals(descriptor.id, PermissionCatalog.descriptor(descriptor.id).id)
            assertTrue(descriptor.definition.isNotBlank())
            assertTrue(descriptor.purpose.isNotBlank())
            assertTrue(descriptor.detectionSource.isNotBlank())
            assertTrue(descriptor.minimumApiLevel >= 1)
            assertTrue(descriptor.optional)
            assertNotNull(descriptor.accessType)
            assertNotNull(descriptor.requestMechanism)
        }
    }

    @Test
    fun `manifest required accesses name their permission and no request is enabled yet`() {
        assertEquals(
            PermissionCatalog.MANIFEST_USAGE_STATS,
            PermissionCatalog.descriptor(PermissionId.USAGE_ACCESS).requiredManifestPermission,
        )
        assertEquals(
            PermissionCatalog.MANIFEST_SYSTEM_ALERT_WINDOW,
            PermissionCatalog.descriptor(PermissionId.DRAW_OVER_OTHER_APPS).requiredManifestPermission,
        )
        assertEquals(
            PermissionCatalog.MANIFEST_POST_NOTIFICATIONS,
            PermissionCatalog.descriptor(PermissionId.POST_NOTIFICATIONS).requiredManifestPermission,
        )
        assertNull(PermissionCatalog.descriptor(PermissionId.APP_NOTIFICATIONS).requiredManifestPermission)
        assertNull(
            PermissionCatalog.descriptor(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION)
                .requiredManifestPermission,
        )
        assertTrue(PermissionCatalog.all.none { it.requestEnabled })
    }

    @Test
    fun `notifications runtime permission and app-wide setting are distinct mechanisms`() {
        val runtime = PermissionCatalog.descriptor(PermissionId.POST_NOTIFICATIONS)
        val appWide = PermissionCatalog.descriptor(PermissionId.APP_NOTIFICATIONS)
        assertEquals(PermissionAccessType.RUNTIME_PERMISSION, runtime.accessType)
        assertEquals(PermissionAccessType.APP_NOTIFICATION_SETTING, appWide.accessType)
        assertEquals(33, runtime.minimumApiLevel)
        assertTrue(appWide.minimumApiLevel < 33)
        assertTrue(runtime.id != appWide.id)
    }

    @Test
    fun `snapshots are immutable and start honestly unknown`() {
        val initial = PermissionSnapshot.initial()
        for (id in PermissionId.entries) {
            val status = initial.status(id)
            assertEquals(PermissionState.Unknown, status.state)
            assertEquals(PermissionReason.NotYetChecked, status.reason)
            assertNull(status.evidence)
        }
        val changed = PermissionSnapshot(
            initial.statuses + (
                PermissionId.USAGE_ACCESS to PermissionStatus(
                    PermissionId.USAGE_ACCESS,
                    PermissionState.Granted,
                    PermissionReason.GrantedBySystem,
                )
                ),
        )
        assertEquals(PermissionState.Unknown, initial.status(PermissionId.USAGE_ACCESS).state)
        assertEquals(PermissionState.Granted, changed.status(PermissionId.USAGE_ACCESS).state)
        assertEquals(
            PermissionState.Unknown,
            PermissionSnapshot(emptyMap()).status(PermissionId.USAGE_ACCESS).state,
        )
    }

    @Test
    fun `state model represents all required authorization semantics`() {
        val states: Set<PermissionState> = setOf(
            PermissionState.Granted,
            PermissionState.NotGranted,
            PermissionState.Denied,
            PermissionState.Restricted,
            PermissionState.NotRequired,
            PermissionState.Unsupported,
            PermissionState.Unknown,
        )
        assertEquals(7, states.size)
        val invalidated = PermissionStatus.invalidated(PermissionId.USAGE_ACCESS)
        assertEquals(PermissionState.Unknown, invalidated.state)
        assertEquals(PermissionReason.Invalidated, invalidated.reason)
        assertNull(invalidated.evidence)
        val unsupported = PermissionStatus.unsupported(PermissionId.POST_NOTIFICATIONS)
        assertEquals(PermissionState.Unsupported, unsupported.state)
        assertEquals(PermissionReason.UnsupportedByPlatform, unsupported.reason)
    }

    @Test
    fun `authorization stays independent from capability support`() {
        val supportStates: Set<CapabilitySupport> = setOf(
            CapabilitySupport.Available,
            CapabilitySupport.Unsupported,
            CapabilitySupport.Unknown,
        )
        assertFalse(CapabilitySupport::class.java.declaredClasses.any { it.simpleName == "PermissionRequired" })
        assertEquals(3, supportStates.size)
        val notGranted = PermissionStatus(
            PermissionId.USAGE_ACCESS,
            PermissionState.NotGranted,
            PermissionReason.NotGrantedByAppOp,
        )
        assertEquals(PermissionState.NotGranted, notGranted.state)
        assertEquals(CapabilitySupport.Available, CapabilitySupport.Available)
    }
}
