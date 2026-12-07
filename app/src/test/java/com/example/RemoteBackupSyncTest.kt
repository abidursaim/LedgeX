package com.example

import com.example.data.backup.RemoteBackupSyncManager
import com.example.domain.CurrencyCatalog
import com.example.model.BackupProviderType
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteBackupSyncTest {

  @Test
  fun `sanitizeFolderSegments strips dot-dot path traversal segments`() {
    val sanitized = RemoteBackupSyncManager.sanitizeFolderSegments("../../etc/StockFolio/../Backups")
    assertEquals(listOf("etc", "StockFolio", "Backups"), sanitized)
    assertFalse(sanitized.contains(".."))
    assertFalse(sanitized.contains("."))
  }

  @Test
  fun `buildTargetUrls constructs Nextcloud WebDAV path automatically`() {
    val target =
      RemoteBackupSyncManager.buildTargetUrls(
        provider = BackupProviderType.NEXTCLOUD,
        serverUrl = "https://cloud.example.com/",
        username = "abidur",
        folder = "Aurex Backups",
      )
    assertEquals(
      "https://cloud.example.com/remote.php/dav/files/abidur/Aurex%20Backups/",
      target.folderUrl,
    )
    assertEquals(
      "https://cloud.example.com/remote.php/dav/files/abidur/Aurex%20Backups/stockfolio_backup.json",
      target.fileUrl,
    )
  }

  @Test
  fun `buildTargetUrls preserves existing WebDAV path and custom json endpoint`() {
    val webdavDirect =
      RemoteBackupSyncManager.buildTargetUrls(
        provider = BackupProviderType.WEBDAV,
        serverUrl = "https://nas.example.com/dav/portfolio.json",
        username = "user",
        folder = "Ignored",
      )
    assertEquals("https://nas.example.com/dav/portfolio.json", webdavDirect.fileUrl)

    val customUrl =
      RemoteBackupSyncManager.buildTargetUrls(
        provider = BackupProviderType.CUSTOM_HTTP,
        serverUrl = "https://backup.example.com/api/store",
        username = "",
        folder = "",
      )
    assertEquals("https://backup.example.com/api/store/stockfolio_backup.json", customUrl.fileUrl)
  }

  @Test(expected = IllegalArgumentException::class)
  fun `buildTargetUrls rejects non-http URLs`() {
    RemoteBackupSyncManager.buildTargetUrls(
      provider = BackupProviderType.CUSTOM_HTTP,
      serverUrl = "ftp://files.example.com/backup.json",
      username = "",
      folder = "",
    )
  }

  @Test
  fun `currency catalog resolves local currency or falls back to BDT`() {
    assertEquals("৳", CurrencyCatalog.resolveDefaultCurrencySymbol(Locale("bn", "BD")))
    assertEquals("৳", CurrencyCatalog.resolveDefaultCurrencySymbol(Locale("en", "")))
    assertEquals("$", CurrencyCatalog.resolveDefaultCurrencySymbol(Locale.US))
    assertEquals("£", CurrencyCatalog.resolveDefaultCurrencySymbol(Locale.UK))

    val all = CurrencyCatalog.allCurrencies(Locale("bn", "BD"))
    assertTrue(all.size > 100)
    assertEquals("BDT", all.first().code)
    assertTrue(all.any { it.code == "USD" && it.symbol == "$" })
    assertTrue(all.any { it.code == "EUR" && it.symbol == "€" })
  }
}
