package com.example.easylife

import com.example.easylife.data.util.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerUnitTest {

    @Test
    fun repositoryUrls_pointToRealGitHubRepoWithoutPlaceholders() {
        assertEquals(
            "https://api.github.com/repos/MarcPutscher/EasyLife/releases/latest",
            AppUpdateManager.LATEST_RELEASE_API_URL
        )
        assertEquals(
            "https://github.com/MarcPutscher/EasyLife/releases/latest",
            AppUpdateManager.LATEST_RELEASE_WEB_URL
        )
    }

    @Test
    fun parseSemanticVersion_handlesPrefixedUnprefixedAndPreReleaseTags() {
        assertEquals(Triple(1, 0, 0), AppUpdateManager.parseSemanticVersion("v1.0.0"))
        assertEquals(Triple(1, 1, 0), AppUpdateManager.parseSemanticVersion("1.1.0"))
        assertEquals(Triple(2, 10, 3), AppUpdateManager.parseSemanticVersion("V2.10.3"))
        assertEquals(Triple(1, 2, 0), AppUpdateManager.parseSemanticVersion("v1.2.0-beta.1"))
        assertEquals(Triple(3, 4, 0), AppUpdateManager.parseSemanticVersion("v3.4"))
        assertNull(AppUpdateManager.parseSemanticVersion(""))
        assertNull(AppUpdateManager.parseSemanticVersion("release-latest"))
    }

    @Test
    fun isNewerVersion_comparesMajorMinorPatchNumerically() {
        // Neuere Versionen
        assertTrue(AppUpdateManager.isNewerVersion("v1.1.0", "1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v2.0.0", "1.9.9"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(AppUpdateManager.isNewerVersion("1.2.1", "v1.2.0"))

        // Gleiche oder ältere Versionen
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.1.0", "v1.1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v0.9.9", "1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.9", "1.1.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.2.0", "1.10.0"))
        assertFalse(AppUpdateManager.isNewerVersion("invalid", "1.0.0"))
    }

    @Test
    fun parseLatestReleaseJson_extractsApkAssetAndReleaseMetadata() {
        val sampleJson = """
            {
              "tag_name": "v1.1.0",
              "name": "EasyLife v1.1.0",
              "html_url": "https://github.com/MarcPutscher/EasyLife/releases/tag/v1.1.0",
              "body": "Neuheiten:\n- Schnellerer Kassenzettel-Scanner\n- \"Split-Bon\" verbessert",
              "assets": [
                {
                  "name": "checksums.txt",
                  "size": 128,
                  "browser_download_url": "https://github.com/MarcPutscher/EasyLife/releases/download/v1.1.0/checksums.txt"
                },
                {
                  "name": "EasyLife-v1.1.0.apk",
                  "size": 18452001,
                  "browser_download_url": "https://github.com/MarcPutscher/EasyLife/releases/download/v1.1.0/EasyLife-v1.1.0.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateManager.parseLatestReleaseJson(sampleJson)
        assertNotNull(release)
        assertEquals("v1.1.0", release!!.tagName)
        assertEquals("1.1.0", release.versionName)
        assertEquals("EasyLife v1.1.0", release.releaseTitle)
        assertTrue(release.releaseNotes.contains("Kassenzettel-Scanner"))
        assertTrue(release.releaseNotes.contains("\"Split-Bon\""))
        assertEquals("EasyLife-v1.1.0.apk", release.apkFileName)
        assertEquals(18452001L, release.apkSizeBytes)
        assertEquals(
            "https://github.com/MarcPutscher/EasyLife/releases/download/v1.1.0/EasyLife-v1.1.0.apk",
            release.apkDownloadUrl
        )
        assertTrue(AppUpdateManager.isNewerVersion(release.tagName, "1.0.0"))
    }

    @Test
    fun parseLatestReleaseJson_handlesMissingApkOrInvalidJsonGracefully() {
        val noApkJson = """{"tag_name": "v1.2.0", "name": "Test", "assets": []}"""
        val parsed = AppUpdateManager.parseLatestReleaseJson(noApkJson)
        assertNotNull(parsed)
        assertNull(parsed!!.apkDownloadUrl)

        assertNull(AppUpdateManager.parseLatestReleaseJson("{}"))
        assertNull(AppUpdateManager.parseLatestReleaseJson("not-json"))
    }
}
