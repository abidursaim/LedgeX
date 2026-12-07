package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.PortfolioRepository
import com.example.model.LocalBackupFrequency
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LocalAutoBackupManager {
  private const val WORK_NAME = "ledgex_auto_local_backup"
  private const val BACKUP_FILE_NAME = "ledgex_auto_backup.json"

  fun persistFolderPermission(context: Context, treeUri: Uri): String {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }
    return resolveFolderDisplayName(context, treeUri)
  }

  fun releaseFolderPermission(context: Context, uriString: String) {
    if (uriString.isBlank()) return
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    runCatching { context.contentResolver.releasePersistableUriPermission(uri, flags) }
  }

  fun resolveFolderDisplayName(context: Context, treeUri: Uri): String {
    val docName =
      runCatching {
          val docId = DocumentsContract.getTreeDocumentId(treeUri)
          val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
          context.contentResolver
            .query(
              docUri,
              arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
              null,
              null,
              null,
            )
            ?.use { cursor ->
              if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }
        .getOrNull()
    if (!docName.isNullOrBlank()) return docName
    val fallback =
      treeUri.lastPathSegment
        ?.substringAfterLast(':')
        ?.substringAfterLast('/')
        ?.trim()
    return fallback?.takeIf { it.isNotEmpty() } ?: "Selected Storage Folder"
  }

  suspend fun writeBackupToFolder(
    context: Context,
    treeUriString: String,
    backupJson: String,
  ): Result<Long> =
    withContext(Dispatchers.IO) {
      try {
        require(treeUriString.isNotBlank()) { "Select a local storage folder first." }
        val treeUri = Uri.parse(treeUriString)
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

        var existingDocUri: Uri? = null
        resolver
          .query(
            childrenUri,
            arrayOf(
              DocumentsContract.Document.COLUMN_DOCUMENT_ID,
              DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
              val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
              if (name == BACKUP_FILE_NAME && idIdx >= 0) {
                val docId = cursor.getString(idIdx)
                existingDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                break
              }
            }
          }

        val targetUri =
          existingDocUri
            ?: DocumentsContract.createDocument(
              resolver,
              parentDocUri,
              "application/json",
              BACKUP_FILE_NAME,
            )
            ?: return@withContext Result.failure(
              IllegalStateException("Could not create backup file in selected folder.")
            )

        val bytes = backupJson.toByteArray(Charsets.UTF_8)
        val written =
          runCatching {
              resolver.openOutputStream(targetUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
                true
              } ?: false
            }
            .getOrElse { false }

        if (!written) {
          resolver.openOutputStream(targetUri, "w")?.use { out ->
            out.write(bytes)
            out.flush()
          }
            ?: return@withContext Result.failure(
              IllegalStateException("Folder write permission was revoked. Please re-select folder.")
            )
        }

        Result.success(System.currentTimeMillis())
      } catch (e: SecurityException) {
        Result.failure(
          IllegalStateException("Folder permission expired. Please select the folder again.", e)
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  fun syncSchedule(
    context: Context,
    frequency: LocalBackupFrequency,
    folderUri: String,
  ) {
    val workManager = WorkManager.getInstance(context.applicationContext)
    if (folderUri.isBlank() || frequency.intervalHours <= 0L) {
      workManager.cancelUniqueWork(WORK_NAME)
      return
    }
    val request =
      PeriodicWorkRequestBuilder<LocalAutoBackupWorker>(
          frequency.intervalHours,
          TimeUnit.HOURS,
        )
        .build()
    workManager.enqueueUniquePeriodicWork(
      WORK_NAME,
      ExistingPeriodicWorkPolicy.UPDATE,
      request,
    )
  }

  fun isScheduledBackupOverdue(
    frequency: LocalBackupFrequency,
    folderUri: String,
    lastBackupMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    if (folderUri.isBlank() || frequency.intervalHours <= 0L) return false
    val intervalMillis = frequency.intervalHours * 3_600_000L
    return lastBackupMillis <= 0L || (nowMillis - lastBackupMillis) >= intervalMillis
  }
}

class LocalAutoBackupWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val repo = PortfolioRepository(applicationContext)
    val settings = repo.getSettingsSnapshot()
    val freq = settings.resolvedLocalBackupFrequency
    if (settings.localAutoBackupUri.isBlank() || freq.intervalHours <= 0L) {
      return Result.success()
    }
    val json = repo.exportPortfolioBackupJson()
    return LocalAutoBackupManager.writeBackupToFolder(
        context = applicationContext,
        treeUriString = settings.localAutoBackupUri,
        backupJson = json,
      )
      .fold(
        onSuccess = { ts ->
          repo.updateSettings(lastLocalBackupMillis = ts)
          Result.success()
        },
        onFailure = { err ->
          if (err is IllegalStateException) Result.failure() else Result.retry()
        },
      )
  }
}
