package com.example

import com.example.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateManagerTest {

  @Test
  fun compareVersions_handlesPatchMinorMajorAndPrereleases() {
    assertTrue(GitHubUpdateManager.isNewerVersion("v2.7.2", "2.7.1"))
    assertTrue(GitHubUpdateManager.isNewerVersion("v2.8", "2.7.1"))
    assertTrue(GitHubUpdateManager.isNewerVersion("3.0.0", "2.9.9"))
    assertTrue(GitHubUpdateManager.isNewerVersion("3.0", "2.9.9"))
    assertTrue(GitHubUpdateManager.isNewerVersion("3.0", "2.9.0"))
    assertFalse(GitHubUpdateManager.isNewerVersion("2.9.0", "3.0"))
    assertFalse(GitHubUpdateManager.isNewerVersion("2.7.0", "2.7.1"))
    assertFalse(GitHubUpdateManager.isNewerVersion("2.7.1-rc1", "2.7.1"))
    assertTrue(GitHubUpdateManager.isNewerVersion("2.7.1", "2.7.1-rc1"))
    assertTrue(GitHubUpdateManager.isNewerVersion("2.8.0-beta.2", "2.8.0-beta.1"))
  }

  @Test
  fun isSafeGitHubUrl_onlyAllowsHttpsGitHubHosts() {
    assertTrue(GitHubUpdateManager.isSafeGitHubUrl("https://github.com/abidursaim/LedgeX-/releases"))
    assertTrue(
      GitHubUpdateManager.isSafeGitHubUrl(
        "https://objects.githubusercontent.com/github-production-release-asset/app.apk"
      )
    )
    assertFalse(GitHubUpdateManager.isSafeGitHubUrl("http://github.com/abidursaim/LedgeX-"))
    assertFalse(GitHubUpdateManager.isSafeGitHubUrl("https://evil.example.com/app.apk"))
    assertFalse(GitHubUpdateManager.isSafeGitHubUrl(null))
  }

  @Test
  fun parseLatestReleaseJson_prefersReleaseApkAsset() {
    val json =
      """
      {
        "tag_name": "v2.8.0",
        "name": "LedgeX v2.8.0",
        "body": "- Improved sync\n- New charts",
        "html_url": "https://github.com/abidursaim/LedgeX-/releases/tag/v2.8.0",
        "published_at": "2026-12-10T08:30:00Z",
        "draft": false,
        "prerelease": false,
        "assets": [
          {
            "name": "LedgeX-v2.8.0-debug.apk",
            "browser_download_url": "https://github.com/abidursaim/LedgeX-/releases/download/v2.8.0/LedgeX-v2.8.0-debug.apk",
            "size": 12345678
          },
          {
            "name": "LedgeX-v2.8.0-release.apk",
            "browser_download_url": "https://github.com/abidursaim/LedgeX-/releases/download/v2.8.0/LedgeX-v2.8.0-release.apk",
            "size": 10485760
          }
        ]
      }
      """.trimIndent()

    val parsed = GitHubUpdateManager.parseLatestReleaseJson(json)
    assertNotNull(parsed)
    assertEquals("v2.8.0", parsed!!.tagName)
    assertEquals("2.8.0", parsed.versionName)
    assertEquals("2026-12-10", parsed.publishedAt)
    assertEquals("LedgeX-v2.8.0-release.apk", parsed.apkAssetName)
    assertEquals(10485760L, parsed.apkSizeBytes)
    assertEquals("10.0 MB", GitHubUpdateManager.formatByteSize(parsed.apkSizeBytes))
  }

  @Test
  fun parseReleasesArrayJson_respectsDraftAndPrereleaseFilter() {
    val json =
      """
      [
        {
          "tag_name": "v3.0.0-draft",
          "draft": true,
          "prerelease": false,
          "html_url": "https://github.com/abidursaim/LedgeX-/releases/tag/v3.0.0-draft"
        },
        {
          "tag_name": "v2.8.0-beta.1",
          "name": "LedgeX v2.8.0 Beta 1",
          "draft": false,
          "prerelease": true,
          "html_url": "https://github.com/abidursaim/LedgeX-/releases/tag/v2.8.0-beta.1"
        },
        {
          "tag_name": "v2.7.2",
          "name": "LedgeX v2.7.2",
          "draft": false,
          "prerelease": false,
          "html_url": "https://github.com/abidursaim/LedgeX-/releases/tag/v2.7.2"
        }
      ]
      """.trimIndent()

    val stableOnly = GitHubUpdateManager.parseReleasesArrayJson(json, includePrereleases = false)
    assertNotNull(stableOnly)
    assertEquals("2.7.2", stableOnly!!.versionName)

    val withPre = GitHubUpdateManager.parseReleasesArrayJson(json, includePrereleases = true)
    assertNotNull(withPre)
    assertEquals("2.8.0-beta.1", withPre!!.versionName)

    val draftOnly =
      """[{"tag_name": "v9.0.0", "draft": true, "prerelease": false}]"""
    assertNull(GitHubUpdateManager.parseReleasesArrayJson(draftOnly, includePrereleases = true))
  }

  @Test
  fun parseReleasesAtom_extractsTagTitleDateAndUrl() {
    val atomXml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom">
        <entry>
          <id>tag:github.com,2008:Repository/12345/v2.9.0</id>
          <updated>2026-12-10T10:15:30Z</updated>
          <link rel="alternate" type="text/html" href="https://github.com/abidursaim/LedgeX-/releases/tag/v2.9.0"/>
          <title>LedgeX v2.9.0 Release</title>
        </entry>
      </feed>
      """.trimIndent()

    val parsed = GitHubUpdateManager.parseReleasesAtom(atomXml)
    assertNotNull(parsed)
    assertEquals("v2.9.0", parsed!!.tagName)
    assertEquals("2.9.0", parsed.versionName)
    assertEquals("LedgeX v2.9.0 Release", parsed.releaseTitle)
    assertEquals("2026-12-10", parsed.publishedAt)
    assertEquals("https://github.com/abidursaim/LedgeX-/releases/tag/v2.9.0", parsed.htmlUrl)
  }

  @Test
  fun sanitizeApkFileName_stripsTraversalAndEnsuresApkExtension() {
    assertEquals(
      "LedgeX-v3.2.2.apk",
      GitHubUpdateManager.sanitizeApkFileName("LedgeX-v3.2.2.apk", "v3.2.2"),
    )
    assertEquals(
      "LedgeX-v3.2.2.apk",
      GitHubUpdateManager.sanitizeApkFileName("../../evil/LedgeX-v3.2.2.apk", "v3.2.2"),
    )
    assertEquals(
      "LedgeX-v3.2.2.apk",
      GitHubUpdateManager.sanitizeApkFileName(null, "v3.2.2"),
    )
    assertEquals(
      "custom_build.apk",
      GitHubUpdateManager.sanitizeApkFileName("custom build", "v3.2.2"),
    )
  }

  @Test
  fun isZipArchiveHeader_detectsValidApkMagicBytes() {
    assertTrue(GitHubUpdateManager.isZipArchiveHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
    assertFalse(GitHubUpdateManager.isZipArchiveHeader("<!DOCTYPE html>".toByteArray()))
    assertFalse(GitHubUpdateManager.isZipArchiveHeader(byteArrayOf(0x50, 0x4B)))
  }

  @Test
  fun parseExpandedAssetsHtml_prefersNonDebugLedgexApkAndRejectsExternalLinks() {
    val html =
      """
      <div>
        <a href="https://evil.example.com/releases/download/v4.1/LedgeX-v4.1.apk">Bad</a>
        <a href="/abidursaim/LedgeX-/releases/download/v4.1/LedgeX-v4.1-debug.apk">Debug</a>
        <a href="/abidursaim/LedgeX-/releases/download/v4.1/LedgeX-v4.1.apk">Release</a>
        <a href="/abidursaim/LedgeX-/releases/download/v4.1/checksums.txt">Notes</a>
      </div>
      """.trimIndent()

    val parsed = GitHubUpdateManager.parseExpandedAssetsHtml(html, "v4.1")
    assertNotNull(parsed)
    assertEquals("LedgeX-v4.1.apk", parsed!!.first)
    assertEquals(
      "https://github.com/abidursaim/LedgeX-/releases/download/v4.1/LedgeX-v4.1.apk",
      parsed.second,
    )

    val noApkHtml = """<a href="/abidursaim/LedgeX-/releases/download/v4.1/checksums.txt">SHA</a>"""
    assertNull(GitHubUpdateManager.parseExpandedAssetsHtml(noApkHtml, "v4.1"))
  }

  @Test
  fun formatShortFingerprint_formatsSha256AndHandlesBlanks() {
    val hex = "818389f1e6a38e0a9e6504cc4c0f5dc5ee272905f55c50487832bcdfd8797c4a"
    assertEquals("81:83:89:F1:E6:A3…", GitHubUpdateManager.formatShortFingerprint(hex))
    assertEquals("Unknown", GitHubUpdateManager.formatShortFingerprint(null))
    assertEquals("Unknown", GitHubUpdateManager.formatShortFingerprint("   "))
  }

  @Test
  fun apkUpdateStateFailed_preservesSignatureMismatchDiagnostics() {
    val regularFailure = com.example.update.ApkUpdateState.Failed(message = "Network error")
    assertFalse(regularFailure.isSignatureMismatch)
    assertNull(regularFailure.installedKeyFingerprint)
    assertNull(regularFailure.archiveKeyFingerprint)
    assertNull(regularFailure.cachedApkFile)

    val conflictFailure =
      com.example.update.ApkUpdateState.Failed(
        message = "Key conflict",
        isSignatureMismatch = true,
        installedKeyFingerprint = "AA:BB:CC:DD:EE:FF…",
        archiveKeyFingerprint = "81:83:89:F1:E6:A3…",
      )
    assertTrue(conflictFailure.isSignatureMismatch)
    assertEquals("AA:BB:CC:DD:EE:FF…", conflictFailure.installedKeyFingerprint)
    assertEquals("81:83:89:F1:E6:A3…", conflictFailure.archiveKeyFingerprint)
  }
}
