package com.example.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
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
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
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

  private const val PREFS_NAME = "stockfolio_prefs"
  const val PREF_AUTO_UPDATE_ENABLED = "github_auto_update_enabled"
  const val PREF_INCLUDE_PRERELEASES = "github_include_prereleases"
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

  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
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

    runCatching {
      manager.notify(UPDATE_NOTIFICATION_ID, notification)
      prefs.edit().putString(PREF_NOTIFIED_VERSION, release.versionName).apply()
    }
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
      GitHubUpdateManager.notifyIfNewRelease(applicationContext, result)
      return Result.success()
    }
    return Result.retry()
  }
}
