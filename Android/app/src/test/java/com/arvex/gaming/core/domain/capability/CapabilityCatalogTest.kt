package com.arvex.gaming.core.domain.capability

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityCatalogTest {

    @Test
    fun every_capability_id_has_exactly_one_descriptor() {
        assertEquals(CapabilityId.entries.size, CapabilityCatalog.descriptors.size)
        for (id in CapabilityId.entries) {
            assertEquals(id, CapabilityCatalog.descriptor(id).id)
        }
    }

    @Test
    fun capability_ids_are_unique() {
        val names = CapabilityId.entries.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun initial_snapshot_is_unknown_not_checked_without_evidence() {
        val snapshot = CapabilitySnapshot.initial()
        for (id in CapabilityId.entries) {
            val status = snapshot.status(id)
            assertEquals(CapabilitySupport.Unknown, status.support)
            assertEquals(CapabilityReason.NotYetChecked, status.reason)
            assertNull(status.evidence)
        }
    }

    @Test
    fun absent_snapshot_entry_is_not_checked() {
        val snapshot = CapabilitySnapshot(emptyMap())
        val status = snapshot.status(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, status.support)
        assertEquals(CapabilityReason.NotYetChecked, status.reason)
    }

    @Test
    fun support_states_are_exhaustively_handled() {
        val states: List<CapabilitySupport> = listOf(
            CapabilitySupport.Available,
            CapabilitySupport.Unsupported,
            CapabilitySupport.Unknown,
        )
        val labels = states.map { state ->
            when (state) {
                CapabilitySupport.Available -> "supported"
                CapabilitySupport.Unsupported -> "unsupported"
                CapabilitySupport.Unknown -> "unknown"
            }
        }
        assertEquals(listOf("supported", "unsupported", "unknown"), labels)
    }

    @Test
    fun support_has_no_permission_state() {
        // Exhaustive when over the sealed hierarchy proves there is no permission variant.
        val states: List<CapabilitySupport> = listOf(
            CapabilitySupport.Available,
            CapabilitySupport.Unsupported,
            CapabilitySupport.Unknown,
        )
        val described = states.map { state ->
            when (state) {
                CapabilitySupport.Available -> "available"
                CapabilitySupport.Unsupported -> "unsupported"
                CapabilitySupport.Unknown -> "unknown"
            }
        }
        assertEquals(listOf("available", "unsupported", "unknown"), described)
    }

    @Test
    fun typed_reasons_keep_not_checked_and_failure_apart() {
        val notChecked: CapabilityReason = CapabilityReason.NotYetChecked
        val failed: CapabilityReason = CapabilityReason.DetectionFailed
        val serviceMissing: CapabilityReason = CapabilityReason.SystemServiceUnavailable
        assertNotEquals(notChecked, failed)
        assertNotEquals(failed, serviceMissing)
        assertEquals(31, (CapabilityReason.ApiLevelTooLow(31) as CapabilityReason.ApiLevelTooLow).requiredApiLevel)
        assertNotEquals(
            CapabilityReason.Invalidated,
            CapabilityReason.NotSupportedByDevice,
        )
    }

    @Test
    fun reasons_have_no_permission_access_state() {
        // Exhaustive when over the sealed hierarchy proves there is no access/permission variant.
        val reasons: List<CapabilityReason> = listOf(
            CapabilityReason.NotYetChecked,
            CapabilityReason.SupportedByEvidence,
            CapabilityReason.NotSupportedByDevice,
            CapabilityReason.ApiLevelTooLow(31),
            CapabilityReason.SystemServiceUnavailable,
            CapabilityReason.DetectionFailed,
            CapabilityReason.InsufficientEvidence,
            CapabilityReason.Invalidated,
        )
        val described = reasons.map { reason ->
            when (reason) {
                CapabilityReason.NotYetChecked -> "not_checked"
                CapabilityReason.SupportedByEvidence -> "supported"
                CapabilityReason.NotSupportedByDevice -> "not_supported"
                is CapabilityReason.ApiLevelTooLow -> "api_low"
                CapabilityReason.SystemServiceUnavailable -> "service_missing"
                CapabilityReason.DetectionFailed -> "failed"
                CapabilityReason.InsufficientEvidence -> "insufficient"
                CapabilityReason.Invalidated -> "invalidated"
            }
        }
        assertTrue("invalidated" in described)
    }

    @Test
    fun status_support_is_independent_from_permission_grants() {
        val descriptor = CapabilityDescriptor(
            id = CapabilityId.SYSTEM_MEMORY,
            group = CapabilityGroup.PERFORMANCE,
            definition = "test",
            detectionSource = "test",
            minimumApiLevel = 1,
            cachePolicy = CapabilityCachePolicy.STATIC,
            invalidationScopes = setOf(CapabilityInvalidationScope.PERMISSION),
            knownOemLimitations = null,
        )
        val status = CapabilityStatus(
            id = CapabilityId.SYSTEM_MEMORY,
            support = CapabilitySupport.Available,
            reason = CapabilityReason.SupportedByEvidence,
            evidence = CapabilityEvidence(descriptor.detectionSource, 1L),
        )
        assertEquals(CapabilitySupport.Available, status.support)
        assertEquals(CapabilityReason.SupportedByEvidence, status.reason)
    }

    @Test
    fun stale_result_is_unknown_invalidated_without_evidence() {
        val status = CapabilityStatus.invalidated(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, status.support)
        assertEquals(CapabilityReason.Invalidated, status.reason)
        assertNull(status.evidence)
    }

    @Test
    fun dynamic_capabilities_use_dynamic_cache_policy() {
        assertEquals(
            CapabilityCachePolicy.DYNAMIC,
            CapabilityCatalog.descriptor(CapabilityId.LOGICAL_PROCESSORS).cachePolicy,
        )
        assertEquals(
            CapabilityCachePolicy.DYNAMIC,
            CapabilityCatalog.descriptor(CapabilityId.BATTERY_TEMPERATURE_READING).cachePolicy,
        )
        assertEquals(
            CapabilityCachePolicy.STATIC,
            CapabilityCatalog.descriptor(CapabilityId.BATTERY_INFORMATION).cachePolicy,
        )
        assertEquals(
            CapabilityCachePolicy.STATIC,
            CapabilityCatalog.descriptor(CapabilityId.THERMAL_STATUS_API).cachePolicy,
        )
    }

    @Test
    fun catalog_descriptors_define_required_metadata() {
        for (id in CapabilityId.entries) {
            val descriptor = CapabilityCatalog.descriptor(id)
            assertTrue(descriptor.definition.isNotBlank())
            assertTrue(descriptor.detectionSource.isNotBlank())
            assertTrue(descriptor.minimumApiLevel >= 1)
            assertTrue(descriptor.invalidationScopes.isNotEmpty())
        }
    }

    @Test
    fun deferred_privileged_metrics_are_not_in_catalog() {
        val names = CapabilityId.entries.map { it.name }
        assertFalse(names.any { it.contains("FPS") || it.contains("UTILIZATION") })
        assertFalse(names.any { it.contains("GPU_FREQUENCY") || it.contains("CPU_TEMPERATURE") })
        assertFalse(names.any { it.contains("SHIZUKU") || it.contains("PRIVILEGED") })
    }
}
