package dev.anilbeesetti.nextplayer.feature.iptv.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    private val assets = listOf("Overtime-1.6.0-arm64-v8a.apk", "Overtime-1.6.0-universal.apk")

    @Test
    fun picksTheApkForThePhonesAbi() {
        assertEquals("Overtime-1.6.0-arm64-v8a.apk", AppUpdater.pickApk(assets, listOf("arm64-v8a", "armeabi-v7a", "armeabi")))
        // No APK of its own (32-bit or x86): the universal one
        assertEquals("Overtime-1.6.0-universal.apk", AppUpdater.pickApk(assets, listOf("armeabi-v7a", "armeabi")))
        assertEquals("Overtime-1.6.0-universal.apk", AppUpdater.pickApk(assets, listOf("x86_64", "x86")))
        assertEquals(null, AppUpdater.pickApk(emptyList(), listOf("arm64-v8a")))
    }

    @Test
    fun comparesVersionsByNumber() {
        assertTrue(AppUpdater.isNewer("1.10.0", "1.9.3"))
        assertTrue(AppUpdater.isNewer("v1.5.2", "1.5.1"))
        assertFalse(AppUpdater.isNewer("1.5.1", "1.5.1"))
        assertFalse(AppUpdater.isNewer("1.4.9", "1.5.0"))
    }

    @Test
    fun notesKeepOnlyWhatsNew() {
        val body = """
            ## New in 1.5.1
            - Finnish letters fixed: **Jyväskylä** shows right
            - See [the guide](https://example.com) for more

            ## Download

            - **Overtime-1.5.1-arm64-v8a.apk**: for almost all phones
            Requires Android 7.0 or newer.
        """.trimIndent()
        assertEquals(
            "Finnish letters fixed: Jyväskylä shows right\nSee the guide for more",
            AppUpdater.cleanNotes(body),
        )
    }
}
