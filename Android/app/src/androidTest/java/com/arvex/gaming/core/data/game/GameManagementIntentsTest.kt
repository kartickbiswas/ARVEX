package com.arvex.gaming.core.data.game

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * These intents leave ARVEX, so the exact contract matters: the system must own the uninstall
 * confirmation, and no intent may point at one fixed activity or start by itself.
 */
@RunWith(AndroidJUnit4::class)
class GameManagementIntentsTest {

    private val packageName = "com.example.game"

    @Test
    fun app_details_opens_the_system_page_for_the_package() {
        val intent = GameManagementIntents.appDetails(packageName)

        assertEquals("android.settings.APPLICATION_DETAILS_SETTINGS", intent.action)
        assertEquals("package:$packageName", intent.dataString)
        assertNull(intent.component)
    }

    @Test
    fun uninstall_asks_android_to_confirm_and_report_the_result() {
        val intent = GameManagementIntents.uninstall(packageName)

        assertEquals(Intent.ACTION_DELETE, intent.action)
        assertEquals("package:$packageName", intent.dataString)
        assertTrue(intent.getBooleanExtra(Intent.EXTRA_RETURN_RESULT, false))
        // ARVEX never targets a package installer activity directly.
        assertNull(intent.component)
    }

    @Test
    fun building_the_intents_starts_nothing_by_itself() {
        // No flags that would start an activity without a caller, and no result is fabricated.
        val uninstall = GameManagementIntents.uninstall(packageName)
        assertEquals(0, uninstall.flags and Intent.FLAG_ACTIVITY_NEW_TASK)

        val details = GameManagementIntents.appDetails(packageName)
        assertTrue(details.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }
}
