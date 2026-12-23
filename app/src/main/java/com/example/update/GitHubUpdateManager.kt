package com.example.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.widget.BaseLedgexWidgetProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class GitHubReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseTitle: String,
  val releaseNotes: String,
  val htmlUrl: String,
  val apkDownloadUrl: String?,
  val apkAssetName: String?,
  val apkSizeBytes: Long,
  val publishedAt: String,
  val isPrerelease: Boolean,
)

data class AppUpdateCheckResult(
  val currentVersion: String,
  val release: GitHubReleaseInfo?,
  val isUpdateAvailable: Boolean,
  val checkedAtMillis: Long,
  val errorMessage: String? = null,
)

sealed interface ApkUpdateState {
  data object Idle : ApkUpdateState

  data class Downloading(
    val progressPercent: Int?,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : ApkUpdateState

  data object Verifying : ApkUpdateState

  data class NeedsInstallPermission(val apkFile: File) : ApkUpdateState

  data class ReadyToInstall(val apkFile: File) : ApkUpdateState

  data class Failed(
    val message: String,
    val fallbackUrl: String? = null,
    val isSignatureMismatch: Boolean = false,
    val installedKeyFingerprint: String? = null,
    val archiveKeyFingerprint: String? = null,
    val cachedApkFile: File? = null,
  ) : ApkUpdateState
}

object GitHubUpdateManager {

  const val GITHUB_OWNER = "abidursaim"
  const val GITHUB_REPO = "LedgeX-"
  const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
  private const val LATEST_RELEASE_API_URL =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
  private const val RELEASES_LIST_API_URL =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
  private const val RELEASES_ATOM_URL =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases.atom"

  private const val PREFS_NAME = "ledgex_prefs"
  const val PREF_AUTO_UPDATE_ENABLED = "github_auto_update_enabled"
  const val PREF_AUTO_DOWNLOAD_ENABLED = "github_auto_download_enabled"
  const val PREF_INCLUDE_PRERELEASES = "github_include_prereleases"
  const val PREF_DISMISSED_UPDATE_TAG = "github_dismissed_update_tag"
  const val PREF_LAST_CHECKED_MS = "github_update_last_checked_ms"
  private const val PREF_LATEST_TAG = "github_latest_tag"
  private const val PREF_LATEST_TITLE = "github_latest_title"
  private const val PREF_LATEST_NOTES = "github_latest_notes"
  private const val PREF_LATEST_HTML_URL = "github_latest_html_url"
  private const val PREF_LATEST_APK_URL = "github_latest_apk_url"
  private const val PREF_LATEST_APK_NAME = "github_latest_apk_name"
  private const val PREF_LATEST_APK_SIZE = "github_latest_apk_size_bytes"
  private const val PREF_LATEST_PUBLISHED_AT = "github_latest_published_at"
  private const val PREF_LATEST_IS_PRERELEASE = "github_latest_is_prerelease"
  private const val PREF_NOTIFIED_VERSION = "github_notified_version"

  const val UPDATE_CHANNEL_ID = "app_updates_channel"
  const val UPDATE_NOTIFICATION_ID = 2071
  const val UPDATE_WORK_NAME = "github_app_update_worker"
  const val NAV_DEST_SETTINGS_ABOUT = "settings_about"

  private const val AUTO_CHECK_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L

  private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var activeDownloadJob: Job? = null
  private var activeDownloadTag: String? = null
  private val _apkUpdateState = MutableStateFlow<ApkUpdateState>(ApkUpdateState.Idle)
  val apkUpdateState: StateFlow<ApkUpdateState> = _apkUpdateState.asStateFlow()

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val downloadClient: OkHttpClient by lazy {
    client
      .newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  fun normalizeVersionString(raw: String): String {
    return raw.trim().removePrefix("v").removePrefix("V").trim()
  }

  fun compareVersions(candidateRaw: String, currentRaw: String): Int {
    val candidateClean = normalizeVersionString(candidateRaw).substringBefore('+')
    val currentClean = normalizeVersionString(currentRaw).substringBefore('+')
    if (candidateClean.isEmpty() && currentClean.isEmpty()) return 0
    if (candidateClean.isEmpty()) return -1
    if (currentClean.isEmpty()) return 1

    val candidateParts = candidateClean.split('-', limit = 2)
    val currentParts = currentClean.split('-', limit = 2)

    val candidateNums = parseNumericCore(candidateParts[0])
    val currentNums = parseNumericCore(currentParts[0])
    val maxLen = maxOf(candidateNums.size, currentNums.size)

    for (i in 0 until maxLen) {
      val a = candidateNums.getOrElse(i) { 0 }
      val b = currentNums.getOrElse(i) { 0 }
      if (a != b) return a.compareTo(b)
    }

    val candidatePre = candidateParts.getOrNull(1)?.takeIf { it.isNotBlank() }
    val currentPre = currentParts.getOrNull(1)?.takeIf { it.isNotBlank() }
    if (candidatePre == null && currentPre == null) return 0
    if (candidatePre == null) return 1
    if (currentPre == null) return -1

    return comparePrereleaseSegments(candidatePre, currentPre)
  }

  fun isNewerVersion(candidateRaw: String, currentRaw: String): Boolean {
    return compareVersions(candidateRaw, currentRaw) > 0
  }

  private fun parseNumericCore(core: String): List<Int> {
    return core.split('.').map { segment ->
      segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
  }

  private fun comparePrereleaseSegments(a: String, b: String): Int {
    val aSegs = a.split('.', '-', '_')
    val bSegs = b.split('.', '-', '_')
    val maxLen = maxOf(aSegs.size, bSegs.size)
    for (i in 0 until maxLen) {
      val left = aSegs.getOrNull(i) ?: return -1
      val right = bSegs.getOrNull(i) ?: return 1
      val leftNum = left.toIntOrNull()
      val rightNum = right.toIntOrNull()
      val cmp =
        when {
          leftNum != null && rightNum != null -> leftNum.compareTo(rightNum)
          leftNum != null -> -1
          rightNum != null -> 1
          else -> left.lowercase(Locale.US).compareTo(right.lowercase(Locale.US))
        }
      if (cmp != 0) return cmp
    }
    return 0
  }

  fun isSafeGitHubUrl(url: String?): Boolean {
    val parsed = url?.trim()?.toHttpUrlOrNull() ?: return false
    if (!parsed.isHttps) return false
    val host = parsed.host.lowercase(Locale.US)
    return host == "github.com" ||
      host == "api.github.com" ||
      host.endsWith(".github.com") ||
      host.endsWith(".githubusercontent.com")
  }

  fun parseLatestReleaseJson(jsonBody: String): GitHubReleaseInfo? {
    val obj = JsonParser(jsonBody).parseTopLevel() as? Map<*, *> ?: return null
    return parseReleaseMap(obj)
  }

  fun parseReleasesArrayJson(
    jsonBody: String,
    includePrereleases: Boolean,
  ): GitHubReleaseInfo? {
    val arr = JsonParser(jsonBody).parseTopLevel() as? List<*> ?: return null
    val candidates = mutableListOf<GitHubReleaseInfo>()
    for (item in arr) {
      val obj = item as? Map<*, *> ?: continue
      val parsed = parseReleaseMap(obj) ?: continue
      if (!includePrereleases && parsed.isPrerelease) continue
      candidates.add(parsed)
    }
    if (candidates.isEmpty()) return null
    return candidates.maxWithOrNull { a, b -> compareVersions(a.versionName, b.versionName) }
  }

  private fun parseReleaseMap(obj: Map<*, *>): GitHubReleaseInfo? {
    if ((obj["draft"] as? Boolean) == true) return null
    val tagName = (obj["tag_name"] as? String).orEmpty().trim()
    val versionName = normalizeVersionString(tagName)
    if (versionName.isBlank()) return null

    val htmlUrl =
      (obj["html_url"] as? String)?.trim()?.takeIf { isSafeGitHubUrl(it) } ?: RELEASES_PAGE_URL
    val releaseTitle = (obj["name"] as? String)?.trim()?.ifBlank { "LedgeX $tagName" } ?: "LedgeX $tagName"
    val releaseNotes = (obj["body"] as? String).orEmpty().trim()
    val publishedAt = formatPublishedDate((obj["published_at"] as? String).orEmpty())
    val isPrerelease = (obj["prerelease"] as? Boolean) == true

    val assets = obj["assets"] as? List<*>
    var chosenApkUrl: String? = null
    var chosenApkName: String? = null
    var chosenApkSize = 0L

    if (assets != null) {
      val apkAssets = mutableListOf<Triple<String, String, Long>>()
      for (item in assets) {
        val asset = item as? Map<*, *> ?: continue
        val assetName = (asset["name"] as? String).orEmpty().trim()
        val downloadUrl = (asset["browser_download_url"] as? String).orEmpty().trim()
        val sizeBytes = ((asset["size"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        if (assetName.lowercase(Locale.US).endsWith(".apk") && isSafeGitHubUrl(downloadUrl)) {
          apkAssets.add(Triple(assetName, downloadUrl, sizeBytes))
        }
      }
      val preferred =
        apkAssets.firstOrNull { (name, _, _) ->
          val lower = name.lowercase(Locale.US)
          lower.contains("release") && lower.contains("ledgex")
        }
          ?: apkAssets.firstOrNull { (name, _, _) ->
            name.lowercase(Locale.US).contains("release")
          }
          ?: apkAssets.firstOrNull { (name, _, _) ->
            val lower = name.lowercase(Locale.US)
            lower.contains("ledgex") && !lower.contains("debug")
          }
          ?: apkAssets.firstOrNull { (name, _, _) ->
            !name.lowercase(Locale.US).contains("debug")
          }
          ?: apkAssets.firstOrNull()

      if (preferred != null) {
        chosenApkName = preferred.first
        chosenApkUrl = preferred.second
        chosenApkSize = preferred.third
      }
    }

    return GitHubReleaseInfo(
      tagName = tagName,
      versionName = versionName,
      releaseTitle = releaseTitle,
      releaseNotes = releaseNotes,
      htmlUrl = htmlUrl,
      apkDownloadUrl = chosenApkUrl,
      apkAssetName = chosenApkName,
      apkSizeBytes = chosenApkSize,
      publishedAt = publishedAt,
      isPrerelease = isPrerelease,
    )
  }

  private class JsonParser(private val src: String) {
    private var idx = 0

    fun parseTopLevel(): Any? =
      runCatching {
        skipWs()
        if (idx >= src.length) null else parseValue()
      }.getOrNull()

    private fun skipWs() {
      while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    private fun parseValue(): Any? {
      skipWs()
      if (idx >= src.length) throw IllegalStateException("Unexpected EOF")
      return when (val ch = src[idx]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't', 'f' -> parseBoolean()
        'n' -> parseNull()
        '-', in '0'..'9' -> parseNumber()
        else -> throw IllegalStateException("Unexpected char $ch")
      }
    }

    private fun parseObject(): Map<String, Any?> {
      idx++ // '{'
      val map = LinkedHashMap<String, Any?>()
      skipWs()
      if (idx < src.length && src[idx] == '}') {
        idx++
        return map
      }
      while (idx < src.length) {
        skipWs()
        val key = parseString()
        skipWs()
        if (idx >= src.length || src[idx] != ':') throw IllegalStateException("Expected :")
        idx++
        map[key] = parseValue()
        skipWs()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else if (idx < src.length && src[idx] == '}') {
          idx++
          return map
        } else {
          throw IllegalStateException("Malformed object")
        }
      }
      return map
    }

    private fun parseArray(): List<Any?> {
      idx++ // '['
      val list = mutableListOf<Any?>()
      skipWs()
      if (idx < src.length && src[idx] == ']') {
        idx++
        return list
      }
      while (idx < src.length) {
        list.add(parseValue())
        skipWs()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else if (idx < src.length && src[idx] == ']') {
          idx++
          return list
        } else {
          throw IllegalStateException("Malformed array")
        }
      }
      return list
    }

    private fun parseString(): String {
      if (idx >= src.length || src[idx] != '"') throw IllegalStateException("Expected string")
      idx++
      val sb = StringBuilder()
      while (idx < src.length) {
        val c = src[idx++]
        when (c) {
          '"' -> return sb.toString()
          '\\' -> {
            if (idx >= src.length) throw IllegalStateException("Bad escape")
            when (val esc = src[idx++]) {
              '"', '\\', '/' -> sb.append(esc)
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (idx + 4 <= src.length) {
                  val hex = src.substring(idx, idx + 4)
                  sb.append(hex.toInt(16).toChar())
                  idx += 4
                }
              }
              else -> sb.append(esc)
            }
          }
          else -> sb.append(c)
        }
      }
      return sb.toString()
    }

    private fun parseBoolean(): Boolean {
      return if (src.startsWith("true", idx)) {
        idx += 4
        true
      } else if (src.startsWith("false", idx)) {
        idx += 5
        false
      } else {
        throw IllegalStateException("Invalid boolean")
      }
    }

    private fun parseNull(): Any? {
      if (src.startsWith("null", idx)) {
        idx += 4
        return null
      }
      throw IllegalStateException("Invalid null")
    }

    private fun parseNumber(): Number {
      val start = idx
      while (idx < src.length) {
        val c = src[idx]
        if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
          idx++
        } else {
          break
        }
      }
      val token = src.substring(start, idx)
      return if (token.contains('.') || token.contains('e') || token.contains('E')) {
        token.toDouble()
      } else {
        token.toLong()
      }
    }
  }

  fun formatPublishedDate(iso8601: String): String {
    val datePart = iso8601.trim().substringBefore('T').trim()
    return if (datePart.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) datePart else ""
  }

  fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
  }

  fun isAutoUpdateEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_AUTO_UPDATE_ENABLED, false)
  }

  fun isAutoDownloadEnabled(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_AUTO_DOWNLOAD_ENABLED, true)
  }

  fun setAutoDownloadEnabled(context: Context, enabled: Boolean) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(PREF_AUTO_DOWNLOAD_ENABLED, enabled)
      .apply()
  }

  fun readDismissedUpdateTag(context: Context): String? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(PREF_DISMISSED_UPDATE_TAG, null)?.takeIf { it.isNotBlank() }
  }

  fun setDismissedUpdateTag(context: Context, tagName: String?) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(PREF_DISMISSED_UPDATE_TAG, tagName.orEmpty())
      .apply()
  }

  fun readIncludePrereleases(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_INCLUDE_PRERELEASES, false)
  }

  fun setIncludePrereleases(context: Context, include: Boolean) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(PREF_INCLUDE_PRERELEASES, include)
      .apply()
  }

  fun setAutoUpdateEnabled(context: Context, enabled: Boolean) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(PREF_AUTO_UPDATE_ENABLED, enabled)
      .apply()
    schedulePeriodicUpdateCheck(context, enabled)
  }

  fun isAutoCheckDue(
    context: Context,
    minIntervalMillis: Long = AUTO_CHECK_INTERVAL_MILLIS,
  ): Boolean {
    if (!isAutoUpdateEnabled(context)) return false
    val lastChecked =
      context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getLong(PREF_LAST_CHECKED_MS, 0L)
    if (lastChecked <= 0L) return true
    return (System.currentTimeMillis() - lastChecked) >= minIntervalMillis
  }

  fun loadCachedState(context: Context): AppUpdateCheckResult {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val currentVersion = normalizeVersionString(BuildConfig.VERSION_NAME)
    val lastChecked = prefs.getLong(PREF_LAST_CHECKED_MS, 0L)
    val cachedTag = prefs.getString(PREF_LATEST_TAG, null)?.takeIf { it.isNotBlank() }

    if (cachedTag == null) {
      return AppUpdateCheckResult(
        currentVersion = currentVersion,
        release = null,
        isUpdateAvailable = false,
        checkedAtMillis = lastChecked,
      )
    }

    val versionName = normalizeVersionString(cachedTag)
    val includePre = prefs.getBoolean(PREF_INCLUDE_PRERELEASES, false)
    val isPre = prefs.getBoolean(PREF_LATEST_IS_PRERELEASE, false)
    val release =
      GitHubReleaseInfo(
        tagName = cachedTag,
        versionName = versionName,
        releaseTitle = prefs.getString(PREF_LATEST_TITLE, null)?.ifBlank { "LedgeX $cachedTag" }
          ?: "LedgeX $cachedTag",
        releaseNotes = prefs.getString(PREF_LATEST_NOTES, null).orEmpty(),
        htmlUrl = prefs.getString(PREF_LATEST_HTML_URL, null)?.takeIf { isSafeGitHubUrl(it) }
          ?: RELEASES_PAGE_URL,
        apkDownloadUrl = prefs.getString(PREF_LATEST_APK_URL, null)?.takeIf { isSafeGitHubUrl(it) },
        apkAssetName = prefs.getString(PREF_LATEST_APK_NAME, null)?.takeIf { it.isNotBlank() },
        apkSizeBytes = prefs.getLong(PREF_LATEST_APK_SIZE, 0L),
        publishedAt = prefs.getString(PREF_LATEST_PUBLISHED_AT, null).orEmpty(),
        isPrerelease = isPre,
      )

    val eligible = includePre || !release.isPrerelease
    val updateAvailable = eligible && isNewerVersion(release.versionName, currentVersion)
    return AppUpdateCheckResult(
      currentVersion = currentVersion,
      release = release,
      isUpdateAvailable = updateAvailable,
      checkedAtMillis = lastChecked,
    )
  }

  private fun persistResult(
    context: Context,
    release: GitHubReleaseInfo?,
    checkedAtMillis: Long,
  ) {
    val editor =
      context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putLong(PREF_LAST_CHECKED_MS, checkedAtMillis)

    if (release != null) {
      editor
        .putString(PREF_LATEST_TAG, release.tagName)
        .putString(PREF_LATEST_TITLE, release.releaseTitle)
        .putString(PREF_LATEST_NOTES, release.releaseNotes)
        .putString(PREF_LATEST_HTML_URL, release.htmlUrl)
        .putString(PREF_LATEST_APK_URL, release.apkDownloadUrl)
        .putString(PREF_LATEST_APK_NAME, release.apkAssetName)
        .putLong(PREF_LATEST_APK_SIZE, release.apkSizeBytes)
        .putString(PREF_LATEST_PUBLISHED_AT, release.publishedAt)
        .putBoolean(PREF_LATEST_IS_PRERELEASE, release.isPrerelease)
    }
    editor.apply()
  }

  suspend fun checkForUpdates(
    context: Context,
    includePrereleases: Boolean = readIncludePrereleases(context),
  ): AppUpdateCheckResult =
    withContext(Dispatchers.IO) {
      val currentVersion = normalizeVersionString(BuildConfig.VERSION_NAME)
      val now = System.currentTimeMillis()
      try {
        val release =
          if (includePrereleases) {
            fetchReleasesList(includePrereleases = true)
          } else {
            fetchLatestOrFallback()
          }
        persistResult(context, release, now)
        val updateAvailable =
          release != null && isNewerVersion(release.versionName, currentVersion)
        AppUpdateCheckResult(
          currentVersion = currentVersion,
          release = release,
          isUpdateAvailable = updateAvailable,
          checkedAtMillis = now,
        )
      } catch (e: Exception) {
        val cached = loadCachedState(context)
        cached.copy(
          errorMessage = e.localizedMessage ?: "Unable to connect to GitHub Releases.",
        )
      }
    }

  private fun fetchLatestOrFallback(): GitHubReleaseInfo? {
    val latestReq = buildGitHubRequest(LATEST_RELEASE_API_URL)
    client.newCall(latestReq).execute().use { response ->
      if (response.isSuccessful) {
        val body = response.body?.string().orEmpty()
        return parseLatestReleaseJson(body)
      }
      if (response.code == 404) {
        return fetchReleasesList(includePrereleases = false)
      }
      if (response.code == 403 || response.code == 429) {
        return fetchReleasesAtomFallback()
          ?: throw IllegalStateException("GitHub API rate limit reached. Open Releases directly or retry later.")
      }
      throw IllegalStateException("GitHub returned HTTP ${response.code}")
    }
  }

  private fun fetchReleasesList(includePrereleases: Boolean): GitHubReleaseInfo? {
    val listReq = buildGitHubRequest(RELEASES_LIST_API_URL)
    client.newCall(listReq).execute().use { response ->
      if (response.isSuccessful) {
        val body = response.body?.string().orEmpty()
        return parseReleasesArrayJson(body, includePrereleases = includePrereleases)
      }
      if (response.code == 404) {
        return null
      }
      if (response.code == 403 || response.code == 429) {
        return fetchReleasesAtomFallback()
          ?: throw IllegalStateException("GitHub API rate limit reached. Open Releases directly or retry later.")
      }
      throw IllegalStateException("GitHub returned HTTP ${response.code}")
    }
  }

  private fun fetchReleasesAtomFallback(): GitHubReleaseInfo? {
    return runCatching {
      val atomReq =
        Request.Builder()
          .url(RELEASES_ATOM_URL)
          .header("User-Agent", "LedgeX-Android/${BuildConfig.VERSION_NAME}")
          .get()
          .build()
      client.newCall(atomReq).execute().use { response ->
        if (!response.isSuccessful) return@runCatching null
        parseReleasesAtom(response.body?.string().orEmpty())
      }
    }.getOrNull()
  }

  fun parseReleasesAtom(atomXml: String): GitHubReleaseInfo? {
    val entryMatch = Regex("<entry>([\\s\\S]*?)</entry>").find(atomXml) ?: return null
    val entry = entryMatch.groupValues[1]
    val linkHref =
      Regex("<link[^>]*href=\"([^\"]+)\"").find(entry)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val tagFromUrl = linkHref.substringAfterLast("/tag/", "").trim()
    val idTag =
      Regex("<id>[^<]*/([^/<]+)</id>").find(entry)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val tagName = tagFromUrl.ifBlank { idTag }
    val versionName = normalizeVersionString(tagName)
    if (versionName.isBlank()) return null

    val titleRaw =
      Regex("<title>([\\s\\S]*?)</title>").find(entry)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val releaseTitle = titleRaw.ifBlank { "LedgeX $tagName" }
    val updatedRaw =
      Regex("<updated>([^<]+)</updated>").find(entry)?.groupValues?.getOrNull(1).orEmpty()
    val safeHtmlUrl = linkHref.takeIf { isSafeGitHubUrl(it) } ?: RELEASES_PAGE_URL

    return GitHubReleaseInfo(
      tagName = tagName,
      versionName = versionName,
      releaseTitle = releaseTitle,
      releaseNotes = "",
      htmlUrl = safeHtmlUrl,
      apkDownloadUrl = null,
      apkAssetName = null,
      apkSizeBytes = 0L,
      publishedAt = formatPublishedDate(updatedRaw),
      isPrerelease = versionName.contains('-'),
    )
  }

  fun parseExpandedAssetsHtml(html: String, baseTagName: String): Pair<String, String>? {
    val hrefRegex = Regex("""href="(/[^"]*/releases/download/[^"]+\.apk)"""", RegexOption.IGNORE_CASE)
    val candidates =
      hrefRegex
        .findAll(html)
        .map { match ->
          val path = match.groupValues[1].trim()
          val fullUrl = "https://github.com$path"
          val assetName = path.substringAfterLast('/').substringBefore('?').trim()
          assetName to fullUrl
        }
        .filter { (_, url) -> isSafeGitHubUrl(url) }
        .toList()
    if (candidates.isEmpty()) return null
    val preferred =
      candidates.firstOrNull { (name, _) ->
        val lower = name.lowercase(Locale.US)
        lower.contains("release") && lower.contains("ledgex")
      }
        ?: candidates.firstOrNull { (name, _) ->
          val lower = name.lowercase(Locale.US)
          lower.contains("ledgex") && !lower.contains("debug")
        }
        ?: candidates.firstOrNull { (name, _) ->
          !name.lowercase(Locale.US).contains("debug")
        }
        ?: candidates.first()
    return sanitizeApkFileName(preferred.first, baseTagName) to preferred.second
  }

  private fun resolveApkDownloadUrl(release: GitHubReleaseInfo): GitHubReleaseInfo {
    val existing = release.apkDownloadUrl?.trim()
    if (!existing.isNullOrBlank() && isSafeGitHubUrl(existing)) {
      return release
    }

    // 1. Try GitHub's expanded_assets HTML fragment (works even when REST API is rate-limited)
    val expandedUrl = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/expanded_assets/${release.tagName}"
    runCatching {
      val req =
        Request.Builder()
          .url(expandedUrl)
          .header("User-Agent", "LedgeX-Android/${BuildConfig.VERSION_NAME}")
          .get()
          .build()
      client.newCall(req).execute().use { response ->
        if (!response.isSuccessful) return@use
        val parsed = parseExpandedAssetsHtml(response.body?.string().orEmpty(), release.tagName)
        if (parsed != null) {
          return release.copy(
            apkAssetName = parsed.first,
            apkDownloadUrl = parsed.second,
          )
        }
      }
    }

    // 2. Fallback: probe the canonical release asset name LedgeX-<tag>.apk via HEAD
    val guessedName = sanitizeApkFileName(release.apkAssetName, release.tagName)
    val guessedUrl =
      "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/download/${release.tagName}/$guessedName"
    if (isSafeGitHubUrl(guessedUrl)) {
      val reachable =
        runCatching {
          val headReq =
            Request.Builder()
              .url(guessedUrl)
              .header("User-Agent", "LedgeX-Android/${BuildConfig.VERSION_NAME}")
              .head()
              .build()
          client.newCall(headReq).execute().use { resp ->
            val len = resp.header("Content-Length")?.toLongOrNull() ?: 0L
            if (resp.isSuccessful && isSafeGitHubUrl(resp.request.url.toString())) {
              release.copy(
                apkAssetName = guessedName,
                apkDownloadUrl = guessedUrl,
                apkSizeBytes = if (release.apkSizeBytes > 0L) release.apkSizeBytes else len,
              )
            } else {
              null
            }
          }
        }.getOrNull()
      if (reachable != null) return reachable
    }

    return release
  }

  private fun buildGitHubRequest(url: String): Request {
    return Request.Builder()
      .url(url)
      .header("Accept", "application/vnd.github+json")
      .header("X-GitHub-Api-Version", "2022-11-28")
      .header("User-Agent", "LedgeX-Android/${BuildConfig.VERSION_NAME}")
      .get()
      .build()
  }

  fun schedulePeriodicUpdateCheck(context: Context, enabled: Boolean) {
    val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
    if (!enabled) {
      workManager.cancelUniqueWork(UPDATE_WORK_NAME)
      return
    }
    val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val request =
      PeriodicWorkRequestBuilder<AppUpdateWorker>(24L, TimeUnit.HOURS)
        .setConstraints(constraints)
        .addTag("github_auto_update")
        .build()
    workManager.enqueueUniquePeriodicWork(
      UPDATE_WORK_NAME,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }

  fun ensureScheduledIfEnabled(context: Context) {
    if (isAutoUpdateEnabled(context)) {
      schedulePeriodicUpdateCheck(context, enabled = true)
    }
  }

  fun createUpdateNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel =
        NotificationChannel(
          UPDATE_CHANNEL_ID,
          "LedgeX GitHub Updates",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Notifies when a new LedgeX release is published on GitHub"
        }
      manager?.createNotificationChannel(channel)
    }
  }

  fun notifyIfNewRelease(context: Context, result: AppUpdateCheckResult) {
    val release = result.release ?: return
    if (!result.isUpdateAvailable) return

    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val lastNotified = prefs.getString(PREF_NOTIFIED_VERSION, null)
    if (lastNotified == release.versionName) return

    createUpdateNotificationChannel(context)
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION, NAV_DEST_SETTINGS_ABOUT)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        UPDATE_NOTIFICATION_ID,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_ledgex_monogram)
        .setContentTitle("LedgeX v${release.versionName} Available")
        .setContentText("A new release (${release.releaseTitle}) is on GitHub. Tap to view & download.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    runCatching {
      manager.notify(UPDATE_NOTIFICATION_ID, notification)
      prefs.edit().putString(PREF_NOTIFIED_VERSION, release.versionName).apply()
    }
  }

  fun sanitizeApkFileName(raw: String?, fallbackTag: String): String {
    val cleanTag =
      fallbackTag.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
    val rawName = raw?.substringAfterLast('/')?.substringAfterLast('\\')?.trim().orEmpty()
    val sanitized = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    val candidate =
      when {
        sanitized.isBlank() || sanitized == "." || sanitized == ".." -> "LedgeX-$cleanTag.apk"
        sanitized.lowercase(Locale.US).endsWith(".apk") -> sanitized
        else -> "$sanitized.apk"
      }
    return candidate.take(120)
  }

  fun isZipArchiveHeader(firstBytes: ByteArray): Boolean {
    return firstBytes.size >= 4 &&
      firstBytes[0] == 0x50.toByte() &&
      firstBytes[1] == 0x4B.toByte()
  }

  fun canInstallUnknownApps(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
      context.packageManager.canRequestPackageInstalls()
  }

  fun createManageUnknownSourcesIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }

  fun createAppInfoIntent(context: Context): Intent {
    return Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.parse("package:${context.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  suspend fun copyApkToUri(
    context: Context,
    sourceApk: File,
    destinationUri: Uri,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(sourceApk.exists() && sourceApk.length() > 1024L) {
          "Downloaded APK file is no longer available."
        }
        val output =
          context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("Could not open destination file for writing.")
        output.use { out ->
          FileInputStream(sourceApk).use { input ->
            input.copyTo(out)
          }
          out.flush()
        }
      }
    }

  fun formatShortFingerprint(hexSha256: String?): String {
    if (hexSha256.isNullOrBlank()) return "Unknown"
    val clean = hexSha256.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
    val prefix = clean.take(12)
    return prefix.chunked(2).joinToString(":") + if (clean.length > 12) "…" else ""
  }

  fun startDownload(
    context: Context,
    release: GitHubReleaseInfo,
    force: Boolean = false,
    onCompleted: ((ApkUpdateState) -> Unit)? = null,
  ) {
    val appCtx = context.applicationContext
    val currentState = _apkUpdateState.value
    if (
      !force &&
        activeDownloadTag == release.tagName &&
        (currentState is ApkUpdateState.Downloading || currentState is ApkUpdateState.Verifying)
    ) {
      return
    }
    activeDownloadJob?.cancel()
    activeDownloadTag = release.tagName
    activeDownloadJob =
      updateScope.launch {
        val finalState =
          downloadAndPrepareApk(appCtx, release) { progress ->
            _apkUpdateState.value = progress
          }
        if (finalState is ApkUpdateState.ReadyToInstall) {
          notifyUpdateReady(appCtx, release)
        }
        if (onCompleted != null) {
          withContext(Dispatchers.Main.immediate) { onCompleted(finalState) }
        }
      }
  }

  fun cancelDownload() {
    activeDownloadJob?.cancel()
    activeDownloadJob = null
    activeDownloadTag = null
    if (_apkUpdateState.value is ApkUpdateState.Downloading || _apkUpdateState.value is ApkUpdateState.Verifying) {
      _apkUpdateState.value = ApkUpdateState.Idle
    }
  }

  fun resetUpdateState() {
    if (_apkUpdateState.value !is ApkUpdateState.Downloading && _apkUpdateState.value !is ApkUpdateState.Verifying) {
      _apkUpdateState.value = ApkUpdateState.Idle
    }
  }

  fun restoreCachedApkState(context: Context, release: GitHubReleaseInfo) {
    if (
      activeDownloadTag == release.tagName &&
        (_apkUpdateState.value is ApkUpdateState.Downloading || _apkUpdateState.value is ApkUpdateState.Verifying)
    ) {
      return
    }
    val updatesDir = File(context.cacheDir, "updates")
    val targetFileName = sanitizeApkFileName(release.apkAssetName, release.tagName)
    val targetFile = File(updatesDir, targetFileName)
    if (!targetFile.exists() || targetFile.length() <= 1024L) return
    if (release.apkSizeBytes > 0L && targetFile.length() != release.apkSizeBytes) return

    val verificationError = verifyDownloadedApk(context, targetFile, release.htmlUrl)
    _apkUpdateState.value =
      when {
        verificationError != null && verificationError.isSignatureMismatch -> verificationError
        verificationError != null -> ApkUpdateState.Idle
        canInstallUnknownApps(context) -> ApkUpdateState.ReadyToInstall(targetFile)
        else -> ApkUpdateState.NeedsInstallPermission(targetFile)
      }
  }

  fun notifyUpdateReady(context: Context, release: GitHubReleaseInfo) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    createUpdateNotificationChannel(context)
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION, NAV_DEST_SETTINGS_ABOUT)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        UPDATE_NOTIFICATION_ID,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_ledgex_monogram)
        .setContentTitle("LedgeX v${release.versionName} Ready to Install")
        .setContentText("Update downloaded from GitHub and verified. Tap to install.")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
      manager.notify(UPDATE_NOTIFICATION_ID, notification)
      prefs.edit().putString(PREF_NOTIFIED_VERSION, release.versionName).apply()
    }
  }

  fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> {
    return runCatching {
      require(apkFile.exists() && apkFile.length() > 0L) {
        "Downloaded APK file is missing."
      }
      val authority = "${context.packageName}.fileprovider"
      val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
      val installIntent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(contentUri, "application/vnd.android.package-archive")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(installIntent)
    }
  }

  suspend fun downloadAndPrepareApk(
    context: Context,
    release: GitHubReleaseInfo,
    onProgress: (ApkUpdateState) -> Unit,
  ): ApkUpdateState =
    withContext(Dispatchers.IO) {
      val resolvedRelease = resolveApkDownloadUrl(release)
      val downloadUrl = resolvedRelease.apkDownloadUrl?.trim()
      if (downloadUrl.isNullOrBlank() || !isSafeGitHubUrl(downloadUrl)) {
        val failed =
          ApkUpdateState.Failed(
            message = "No direct APK file is attached to this release. Open GitHub Releases instead.",
            fallbackUrl = resolvedRelease.htmlUrl,
          )
        withContext(Dispatchers.Main.immediate) { onProgress(failed) }
        return@withContext failed
      }

      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      val targetFileName = sanitizeApkFileName(resolvedRelease.apkAssetName, resolvedRelease.tagName)
      val targetFile = File(updatesDir, targetFileName)
      val tempFile = File(updatesDir, "$targetFileName.part")

      updatesDir.listFiles()?.forEach { existing ->
        if (existing.name != targetFileName) {
          existing.delete()
        }
      }

      if (
        targetFile.exists() &&
          targetFile.length() > 1024L &&
          (resolvedRelease.apkSizeBytes <= 0L || targetFile.length() == resolvedRelease.apkSizeBytes)
      ) {
        withContext(Dispatchers.Main.immediate) { onProgress(ApkUpdateState.Verifying) }
        val cachedFailure = verifyDownloadedApk(context, targetFile, resolvedRelease.htmlUrl)
        if (cachedFailure == null) {
          val readyState =
            if (canInstallUnknownApps(context)) {
              ApkUpdateState.ReadyToInstall(targetFile)
            } else {
              ApkUpdateState.NeedsInstallPermission(targetFile)
            }
          withContext(Dispatchers.Main.immediate) { onProgress(readyState) }
          return@withContext readyState
        } else if (cachedFailure.isSignatureMismatch) {
          withContext(Dispatchers.Main.immediate) { onProgress(cachedFailure) }
          return@withContext cachedFailure
        } else {
          targetFile.delete()
        }
      }

      withContext(Dispatchers.Main.immediate) {
        onProgress(
          ApkUpdateState.Downloading(
            progressPercent = if (release.apkSizeBytes > 0L) 0 else null,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
          )
        )
      }

      try {
        val request =
          Request.Builder()
            .url(downloadUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "LedgeX-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()

        downloadClient.newCall(request).execute().use { response ->
          val finalUrl = response.request.url.toString()
          if (!isSafeGitHubUrl(finalUrl)) {
            throw IllegalStateException("Blocked unexpected download host.")
          }
          if (!response.isSuccessful) {
            throw IllegalStateException("GitHub download failed (HTTP ${response.code}).")
          }
          val body =
            response.body ?: throw IllegalStateException("Empty APK download response from GitHub.")
          val reportedLength =
            body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes.coerceAtLeast(0L)

          var downloaded = 0L
          var lastReportedPercent = -1
          var lastReportedAtMs = 0L
          val buffer = ByteArray(16 * 1024)

          body.byteStream().use { input ->
            FileOutputStream(tempFile).use { output ->
              while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read

                val nowMs = System.currentTimeMillis()
                val percent =
                  if (reportedLength > 0L) {
                    ((downloaded * 100L) / reportedLength).toInt().coerceIn(0, 100)
                  } else {
                    null
                  }
                val shouldEmit =
                  (percent != null && percent != lastReportedPercent) ||
                    (nowMs - lastReportedAtMs >= 120L)
                if (shouldEmit) {
                  lastReportedPercent = percent ?: -1
                  lastReportedAtMs = nowMs
                  val progressState =
                    ApkUpdateState.Downloading(
                      progressPercent = percent,
                      downloadedBytes = downloaded,
                      totalBytes = reportedLength,
                    )
                  withContext(Dispatchers.Main.immediate) { onProgress(progressState) }
                }
              }
              output.flush()
            }
          }
        }

        if (targetFile.exists()) {
          targetFile.delete()
        }
        if (!tempFile.renameTo(targetFile)) {
          tempFile.copyTo(targetFile, overwrite = true)
          tempFile.delete()
        }

        withContext(Dispatchers.Main.immediate) { onProgress(ApkUpdateState.Verifying) }

        val verificationError = verifyDownloadedApk(context, targetFile, resolvedRelease.htmlUrl)
        if (verificationError != null) {
          if (!verificationError.isSignatureMismatch) {
            targetFile.delete()
          }
          withContext(Dispatchers.Main.immediate) { onProgress(verificationError) }
          return@withContext verificationError
        }

        val finalState =
          if (canInstallUnknownApps(context)) {
            ApkUpdateState.ReadyToInstall(targetFile)
          } else {
            ApkUpdateState.NeedsInstallPermission(targetFile)
          }
        withContext(Dispatchers.Main.immediate) { onProgress(finalState) }
        return@withContext finalState
      } catch (cancel: CancellationException) {
        tempFile.delete()
        withContext(Dispatchers.Main.immediate) { onProgress(ApkUpdateState.Idle) }
        throw cancel
      } catch (e: Exception) {
        tempFile.delete()
        val failed =
          ApkUpdateState.Failed(
            message = e.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Unable to download the update APK.",
            fallbackUrl = release.htmlUrl,
          )
        withContext(Dispatchers.Main.immediate) { onProgress(failed) }
        return@withContext failed
      }
    }

  private fun verifyDownloadedApk(
    context: Context,
    apkFile: File,
    fallbackUrl: String?,
  ): ApkUpdateState.Failed? {
    if (!apkFile.exists() || apkFile.length() < 1024L) {
      return ApkUpdateState.Failed(
        message = "Downloaded file is too small to be a valid APK.",
        fallbackUrl = fallbackUrl,
      )
    }

    val header = ByteArray(4)
    val bytesRead = FileInputStream(apkFile).use { it.read(header) }
    if (bytesRead < 4 || !isZipArchiveHeader(header)) {
      return ApkUpdateState.Failed(
        message = "Downloaded file is not a valid Android APK package.",
        fallbackUrl = fallbackUrl,
      )
    }

    val pm = context.packageManager
    val archiveInfo = getPackageArchiveInfoCompat(pm, apkFile.absolutePath)
      ?: return ApkUpdateState.Failed(
        message = "Could not read APK package info. The download may be corrupted.",
        fallbackUrl = fallbackUrl,
      )

    if (archiveInfo.packageName != context.packageName) {
      return ApkUpdateState.Failed(
        message = "Package ID mismatch (${archiveInfo.packageName} vs ${context.packageName}).",
        fallbackUrl = fallbackUrl,
      )
    }

    val installedInfo = getInstalledPackageInfoCompat(pm, context.packageName)
    if (installedInfo != null) {
      val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
      val installedVersionCode = PackageInfoCompat.getLongVersionCode(installedInfo)
      if (archiveVersionCode < installedVersionCode) {
        return ApkUpdateState.Failed(
          message =
            "The downloaded build (#$archiveVersionCode) is older than your installed build (#$installedVersionCode).",
          fallbackUrl = fallbackUrl,
        )
      }

      val installedCerts = extractCertSha256Set(installedInfo)
      val archiveCerts = extractCertSha256Set(archiveInfo)
      if (
        installedCerts.isNotEmpty() &&
          archiveCerts.isNotEmpty() &&
          installedCerts.intersect(archiveCerts).isEmpty()
      ) {
        val installedShort = formatShortFingerprint(installedCerts.firstOrNull())
        val archiveShort = formatShortFingerprint(archiveCerts.firstOrNull())
        return ApkUpdateState.Failed(
          message =
            "Package conflict detected: your installed build was signed with a different key than this GitHub release, so Android forbids updating directly over it. Save the APK below, back up your portfolio, uninstall the old app once, and install the new build — future in-app updates will then install smoothly.",
          fallbackUrl = fallbackUrl,
          isSignatureMismatch = true,
          installedKeyFingerprint = installedShort,
          archiveKeyFingerprint = archiveShort,
          cachedApkFile = apkFile,
        )
      }
    }

    return null
  }

  private fun getPackageArchiveInfoCompat(
    pm: PackageManager,
    archivePath: String,
  ): PackageInfo? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getPackageArchiveInfo(
        archivePath,
        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
      )
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      @Suppress("DEPRECATION")
      pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNING_CERTIFICATES)
    } else {
      @Suppress("DEPRECATION")
      pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNATURES)
    }
  }

  private fun getInstalledPackageInfoCompat(
    pm: PackageManager,
    packageName: String,
  ): PackageInfo? {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(
          packageName,
          PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
        )
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
      }
    }.getOrNull()
  }

  private fun extractCertSha256Set(packageInfo: PackageInfo): Set<String> {
    val signatures =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val signingInfo = packageInfo.signingInfo
        signingInfo?.apkContentsSigners?.takeIf { it.isNotEmpty() }?.toList()
          ?: signingInfo?.signingCertificateHistory?.takeIf { it.isNotEmpty() }?.toList()
          ?: @Suppress("DEPRECATION") packageInfo.signatures?.toList().orEmpty()
      } else {
        @Suppress("DEPRECATION") packageInfo.signatures?.toList().orEmpty()
      }

    if (signatures.isEmpty()) return emptySet()
    val digest = MessageDigest.getInstance("SHA-256")
    return signatures
      .mapNotNull { sig ->
        runCatching {
          digest.digest(sig.toByteArray()).joinToString("") { b -> String.format(Locale.US, "%02x", b) }
        }.getOrNull()
      }
      .toSet()
  }
}

class AppUpdateWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    if (!GitHubUpdateManager.isAutoUpdateEnabled(applicationContext)) {
      return Result.success()
    }
    val result = GitHubUpdateManager.checkForUpdates(applicationContext)
    if (result.errorMessage == null) {
      val release = result.release
      if (
        result.isUpdateAvailable &&
          release != null &&
          GitHubUpdateManager.isAutoDownloadEnabled(applicationContext)
      ) {
        val dlState =
          GitHubUpdateManager.downloadAndPrepareApk(applicationContext, release) {}
        if (dlState is ApkUpdateState.ReadyToInstall || dlState is ApkUpdateState.NeedsInstallPermission) {
          GitHubUpdateManager.notifyUpdateReady(applicationContext, release)
        } else {
          GitHubUpdateManager.notifyIfNewRelease(applicationContext, result)
        }
      } else {
        GitHubUpdateManager.notifyIfNewRelease(applicationContext, result)
      }
      return Result.success()
    }
    return Result.retry()
  }
}
