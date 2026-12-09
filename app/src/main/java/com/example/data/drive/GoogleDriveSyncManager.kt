package com.example.data.drive

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class GoogleAccountProfile(
  val email: String,
  val displayName: String,
)

sealed interface DriveTokenOutcome {
  data class Token(val accessToken: String) : DriveTokenOutcome

  data class NeedsConsent(val pendingIntent: PendingIntent) : DriveTokenOutcome

  data class Failure(val message: String) : DriveTokenOutcome
}

class GoogleDriveSyncManager {

  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .build()

  suspend fun signInWithGoogle(context: Context): Result<GoogleAccountProfile> {
    val activity = context as? Activity
      ?: return Result.failure(IllegalStateException("Activity context required for Google Sign-In."))
    val clientId =
      try {
        context.getString(R.string.default_web_client_id)
      } catch (_: Exception) {
        return Result.failure(
          IllegalStateException("Google OAuth client ID (default_web_client_id) is missing.")
        )
      }

    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    return try {
      val result = credentialManager.getCredential(activity, request)
      val cred = result.credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
        Result.success(
          GoogleAccountProfile(
            email = googleCred.id,
            displayName = googleCred.displayName ?: googleCred.id,
          )
        )
      } else {
        Result.failure(IllegalStateException("Unexpected credential type returned."))
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled: ${e.message}")
      Result.failure(e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed", e)
      Result.failure(e)
    }
  }

  suspend fun signOutGoogle(context: Context) {
    try {
      CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    } catch (e: Exception) {
      Log.w(TAG, "Clear credential state failed: ${e.message}")
    }
  }

  suspend fun authorizeDriveAccess(context: Context): DriveTokenOutcome {
    val activity = context as? Activity
      ?: return DriveTokenOutcome.Failure("Activity required to authorize Google Drive.")
    val authRequest =
      AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
        .build()

    return try {
      val result = Identity.getAuthorizationClient(activity).authorize(authRequest).awaitTask()
      val pending = result.pendingIntent
      val token = result.accessToken
      when {
        result.hasResolution() && pending != null -> DriveTokenOutcome.NeedsConsent(pending)
        !token.isNullOrBlank() -> DriveTokenOutcome.Token(token)
        else -> DriveTokenOutcome.Failure("No Google Drive access token received.")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      DriveTokenOutcome.Failure(e.localizedMessage ?: "Failed to authorize Google Drive.")
    }
  }

  private suspend fun <T> Task<T>.awaitTask(): T =
    suspendCancellableCoroutine { continuation ->
      addOnSuccessListener { result ->
        if (continuation.isActive) continuation.resume(result)
      }
      addOnFailureListener { e ->
        if (continuation.isActive) continuation.resumeWithException(e)
      }
      addOnCanceledListener {
        continuation.cancel()
      }
    }

  fun extractAccessTokenFromResult(context: Context, data: Intent?): Result<String> {
    return try {
      val authResult = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
      val token = authResult.accessToken
      if (token.isNullOrBlank()) {
        Result.failure(IllegalStateException("Drive authorization was not granted."))
      } else {
        Result.success(token)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun uploadBackup(accessToken: String, backupJson: String): Result<Long> =
    withContext(Dispatchers.IO) {
      try {
        val existingId = findBackupFileId(accessToken)
        val metadata =
          JSONObject().apply {
            put("name", BACKUP_FILENAME)
            if (existingId == null) {
              put("parents", JSONArray().put("appDataFolder"))
            }
          }

        val multipartBody =
          MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addPart(
              metadata.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .addPart(
              backupJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .build()

        val reqBuilder =
          Request.Builder()
            .header("Authorization", "Bearer $accessToken")

        val request =
          if (existingId == null) {
            reqBuilder
              .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
              .post(multipartBody)
              .build()
          } else {
            reqBuilder
              .url("https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=multipart")
              .patch(multipartBody)
              .build()
          }

        client.newCall(request).execute().use { resp ->
          if (!resp.isSuccessful) {
            val errBody = resp.body?.string().orEmpty()
            return@withContext Result.failure(
              IllegalStateException("Drive upload failed (${resp.code}): $errBody")
            )
          }
          Result.success(System.currentTimeMillis())
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun downloadBackup(accessToken: String): Result<String?> =
    withContext(Dispatchers.IO) {
      try {
        val fileId = findBackupFileId(accessToken) ?: return@withContext Result.success(null)
        val req =
          Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .header("Authorization", "Bearer $accessToken")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("Drive download failed (${resp.code})")
            )
          }
          Result.success(resp.body?.string())
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun findBackupFileId(accessToken: String): String? {
    return queryBackupFileId(accessToken, BACKUP_FILENAME)
      ?: queryBackupFileId(accessToken, LEGACY_BACKUP_FILENAME)
  }

  private fun queryBackupFileId(accessToken: String, filename: String): String? {
    val req =
      Request.Builder()
        .url(
          "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D%27$filename%27&fields=files(id,name,modifiedTime)"
        )
        .header("Authorization", "Bearer $accessToken")
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IllegalStateException("Drive query failed (${resp.code})")
      }
      val body = resp.body?.string() ?: return null
      val files = JSONObject(body).optJSONArray("files") ?: return null
      return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }
  }

  companion object {
    private const val TAG = "DriveSync"
    const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    private const val BACKUP_FILENAME = "ledgex_backup.json"
    private const val LEGACY_BACKUP_FILENAME = "stockfolio_backup.json"
  }
}
