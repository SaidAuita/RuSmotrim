package com.rusmotrim.app.data.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmotrimAppUpdaterTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun versionComparisonHandlesTagsAndDecimalsCorrectly() {
        assertTrue(SmotrimAppUpdater.isRemoteVersionNewer("1.06", "v1.07"))
        assertTrue(SmotrimAppUpdater.isRemoteVersionNewer("1.07", "1.07.1"))
        assertFalse(SmotrimAppUpdater.isRemoteVersionNewer("1.07", "v1.07"))
        assertFalse(SmotrimAppUpdater.isRemoteVersionNewer("1.07", "v1.06"))
    }

    @Test
    fun parsesGitHubReleaseForAndroidAndWindows() {
        val sample = """
            {
              "tag_name": "v1.07",
              "body": "Dual-source auto-updater & TV long-back exit dialog",
              "assets": [
                {
                  "name": "RuSmotrim-v1.07.apk",
                  "size": 14310000,
                  "browser_download_url": "https://github.com/SaidAuita/RuSmotrim/releases/download/v1.07/RuSmotrim-v1.07.apk"
                },
                {
                  "name": "RuSmotrim-v1.07-Win11-Portable.zip",
                  "size": 78500000,
                  "browser_download_url": "https://github.com/SaidAuita/RuSmotrim/releases/download/v1.07/RuSmotrim-v1.07-Win11-Portable.zip"
                }
              ]
            }
        """.trimIndent()
        val obj = json.parseToJsonElement(sample).jsonObject

        val androidCand = SmotrimAppUpdater.parseGitHubReleaseObject(obj, isWindowsDesktop = false, preferWindowsPortable = false)
        assertNotNull(androidCand)
        assertEquals("v1.07", androidCand!!.tagName)
        assertEquals("RuSmotrim-v1.07.apk", androidCand.assetName)
        assertEquals("GitHub", androidCand.sourceLabel)

        val winCand = SmotrimAppUpdater.parseGitHubReleaseObject(obj, isWindowsDesktop = true, preferWindowsPortable = true)
        assertNotNull(winCand)
        assertEquals("RuSmotrim-v1.07-Win11-Portable.zip", winCand!!.assetName)
    }

    @Test
    fun parsesHuggingFaceManifestForAndroidAndWindows() {
        val sample = """
            {
              "schema": 1,
              "tag_name": "v1.07",
              "release_notes": "Hugging Face mirror",
              "apk_name": "RuSmotrim-v1.07.apk",
              "size_bytes": 14310000,
              "win_portable_name": "RuSmotrim-v1.07-Win11-Portable.zip",
              "win_portable_size_bytes": 78500000
            }
        """.trimIndent()
        val obj = json.parseToJsonElement(sample).jsonObject

        val androidCand = SmotrimAppUpdater.parseHuggingFaceManifestObject(obj, isWindowsDesktop = false, preferWindowsPortable = false)
        assertNotNull(androidCand)
        assertEquals("Hugging Face", androidCand!!.sourceLabel)
        assertTrue(androidCand.downloadUrl.endsWith("/app/RuSmotrim-v1.07.apk"))

        val winCand = SmotrimAppUpdater.parseHuggingFaceManifestObject(obj, isWindowsDesktop = true, preferWindowsPortable = true)
        assertNotNull(winCand)
        assertTrue(winCand!!.downloadUrl.endsWith("/app/RuSmotrim-v1.07-Win11-Portable.zip"))
    }
}
