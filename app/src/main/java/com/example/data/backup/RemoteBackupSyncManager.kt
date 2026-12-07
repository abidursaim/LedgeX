package com.example.data.backup

import com.example.model.BackupProviderType
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class RemoteBackupTarget(
  val folderUrl: String,
  val fileUrl: String,
)

class RemoteBackupSyncManager {

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  suspend fun testConnection(
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    secret: String,
    folder: String,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val target = buildTargetUrls(provider, serverUrl, username, folder)
        val authHeader = buildAuthHeader(provider, username, secret)

        when (provider) {
          BackupProviderType.NEXTCLOUD, BackupProviderType.WEBDAV -> {
            ensureWebDavFolder(target.folderUrl, authHeader)
            val propfindBody =
              "<?xml version=\"1.0\"?><d:propfind xmlns:d=\"DAV:\"><d:prop><d:resourcetype/></d:prop></d:propfind>"
                .toRequestBody("application/xml; charset=utf-8".toMediaType())
            val req =
              Request.Builder()
                .url(target.folderUrl)
                .method("PROPFIND", propfindBody)
                .header("Depth", "0")
                .applyAuth(authHeader)
                .build()
            client.newCall(req).execute().use { resp ->
              when {
                resp.isSuccessful || resp.code == 207 ->
                  Result.success("Connected successfully to ${provider.label}")
                resp.code == 401 || resp.code == 403 ->
                  Result.failure(
                    IllegalStateException("Authentication failed (${resp.code}). Check username/app password.")
                  )
                else ->
                  Result.failure(IllegalStateException("Server returned HTTP ${resp.code}"))
              }
            }
          }

          BackupProviderType.CUSTOM_HTTP -> {
            val req =
              Request.Builder()
                .url(target.fileUrl)
                .head()
                .applyAuth(authHeader)
                .build()
            client.newCall(req).execute().use { resp ->
              if (resp.isSuccessful || resp.code == 404 || resp.code == 405) {
                Result.success("Endpoint reachable (${resp.code})")
              } else if (resp.code == 401 || resp.code == 403) {
                Result.failure(IllegalStateException("Unauthorized (${resp.code}). Check token."))
              } else {
                Result.failure(IllegalStateException("Server returned HTTP ${resp.code}"))
              }
            }
          }

          else -> Result.failure(IllegalStateException("Provider does not use remote endpoint."))
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun uploadBackup(
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    secret: String,
    folder: String,
    backupJson: String,
  ): Result<Long> =
    withContext(Dispatchers.IO) {
      try {
        val target = buildTargetUrls(provider, serverUrl, username, folder)
        val authHeader = buildAuthHeader(provider, username, secret)

        if (provider == BackupProviderType.NEXTCLOUD || provider == BackupProviderType.WEBDAV) {
          ensureWebDavFolder(target.folderUrl, authHeader)
        }

        val body = backupJson.toRequestBody("application/json; charset=utf-8".toMediaType())
        val req =
          Request.Builder()
            .url(target.fileUrl)
            .put(body)
            .applyAuth(authHeader)
            .build()

        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("${provider.label} upload failed (HTTP ${resp.code})")
            )
          }
          Result.success(System.currentTimeMillis())
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun downloadBackup(
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    secret: String,
    folder: String,
  ): Result<String?> =
    withContext(Dispatchers.IO) {
      try {
        val target = buildTargetUrls(provider, serverUrl, username, folder)
        val authHeader = buildAuthHeader(provider, username, secret)
        val req =
          Request.Builder()
            .url(target.fileUrl)
            .get()
            .applyAuth(authHeader)
            .build()

        client.newCall(req).execute().use { resp ->
          when {
            resp.code == 404 -> Result.success(null)
            !resp.isSuccessful ->
              Result.failure(
                IllegalStateException("${provider.label} restore failed (HTTP ${resp.code})")
              )
            else -> Result.success(resp.body?.string())
          }
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun ensureWebDavFolder(folderUrl: String, authHeader: String?) {
    if (folderUrl.isBlank()) return
    val mkcolReq =
      Request.Builder()
        .url(folderUrl)
        .method("MKCOL", ByteArray(0).toRequestBody(null))
        .applyAuth(authHeader)
        .build()
    runCatching {
      client.newCall(mkcolReq).execute().close()
    }
  }

  private fun buildAuthHeader(
    provider: BackupProviderType,
    username: String,
    secret: String,
  ): String? {
    return when (provider) {
      BackupProviderType.NEXTCLOUD, BackupProviderType.WEBDAV ->
        if (username.isNotBlank() || secret.isNotBlank()) Credentials.basic(username.trim(), secret)
        else null
      BackupProviderType.CUSTOM_HTTP ->
        if (secret.isNotBlank()) {
          if (secret.startsWith("Bearer ", true) || secret.startsWith("Basic ", true)) secret
          else "Bearer $secret"
        } else null
      else -> null
    }
  }

  private fun Request.Builder.applyAuth(authHeader: String?): Request.Builder {
    if (!authHeader.isNullOrBlank()) {
      header("Authorization", authHeader)
    }
    return this
  }

  companion object {
    const val BACKUP_FILENAME = "stockfolio_backup.json"

    fun sanitizeFolderSegments(rawFolder: String): List<String> {
      return rawFolder
        .split("/")
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "." && it != ".." }
        .map { segment -> segment.replace(Regex("[^A-Za-z0-9._\\- ]"), "") }
        .filter { it.isNotEmpty() }
    }

    fun buildTargetUrls(
      provider: BackupProviderType,
      serverUrl: String,
      username: String,
      folder: String,
    ): RemoteBackupTarget {
      val trimmedUrl = serverUrl.trim().trimEnd('/')
      val parsed =
        trimmedUrl.toHttpUrlOrNull()
          ?: throw IllegalArgumentException("Enter a valid http:// or https:// server URL.")
      require(parsed.scheme == "https" || parsed.scheme == "http") {
        "Only http:// or https:// URLs are supported."
      }

      val cleanFolders = sanitizeFolderSegments(folder.ifBlank { "StockFolio" })
      val encodedFolderPath =
        cleanFolders.joinToString("/") { seg ->
          URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }

      return when (provider) {
        BackupProviderType.NEXTCLOUD -> {
          require(username.trim().isNotEmpty()) { "Nextcloud username is required." }
          val cleanUser = URLEncoder.encode(username.trim(), "UTF-8").replace("+", "%20")
          val davBase =
            if (trimmedUrl.contains("/remote.php/dav", ignoreCase = true)) {
              trimmedUrl
            } else {
              "$trimmedUrl/remote.php/dav/files/$cleanUser"
            }
          val folderUrl =
            if (encodedFolderPath.isNotEmpty()) "$davBase/$encodedFolderPath/" else "$davBase/"
          RemoteBackupTarget(folderUrl = folderUrl, fileUrl = "$folderUrl$BACKUP_FILENAME")
        }

        BackupProviderType.WEBDAV -> {
          if (trimmedUrl.endsWith(".json", ignoreCase = true)) {
            val parent = trimmedUrl.substringBeforeLast('/') + "/"
            RemoteBackupTarget(folderUrl = parent, fileUrl = trimmedUrl)
          } else {
            val folderUrl =
              if (encodedFolderPath.isNotEmpty()) "$trimmedUrl/$encodedFolderPath/"
              else "$trimmedUrl/"
            RemoteBackupTarget(folderUrl = folderUrl, fileUrl = "$folderUrl$BACKUP_FILENAME")
          }
        }

        BackupProviderType.CUSTOM_HTTP -> {
          val fileUrl =
            if (trimmedUrl.endsWith(".json", ignoreCase = true) || trimmedUrl.contains("?")) {
              trimmedUrl
            } else {
              "$trimmedUrl/$BACKUP_FILENAME"
            }
          RemoteBackupTarget(folderUrl = trimmedUrl, fileUrl = fileUrl)
        }

        else -> RemoteBackupTarget(folderUrl = "", fileUrl = "")
      }
    }
  }
}
