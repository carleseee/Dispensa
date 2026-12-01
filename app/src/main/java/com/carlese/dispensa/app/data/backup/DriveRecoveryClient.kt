package com.carlese.dispensa.app.data.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.UUID

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Error(val message: String) : DriveAuthOutcome
}

class DriveUnauthorizedException(message: String) : IOException(message)

data class DriveFile(val id: String, val content: String)

/**
 * Minimal Google Drive app-data client.
 *
 * The recovery phrases live in a single hidden file inside the user's Drive
 * "appDataFolder": it is private to this app, survives uninstalls, and is never
 * exposed in the user's visible Drive. Same approach used by Simple Proxy.
 */
object DriveRecoveryClient {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val FILE_NAME = "dispensa-recovery-v1.json"
    private const val FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id"
    private const val TIMEOUT_MS = 15_000

    suspend fun authorizeSilently(context: Context): DriveAuthOutcome = try {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(context).authorize(request).await()
        val token = result.accessToken
        val pending = result.pendingIntent
        when {
            !result.hasResolution() && !token.isNullOrBlank() -> DriveAuthOutcome.Authorized(token)
            pending != null -> DriveAuthOutcome.NeedsConsent(pending)
            else -> DriveAuthOutcome.Error("Google Drive authorization unavailable")
        }
    } catch (t: Throwable) {
        DriveAuthOutcome.Error(t.localizedMessage ?: "Google Drive authorization error")
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): Result<String> = runCatching {
        val authResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        authResult.accessToken?.takeIf { it.isNotBlank() }
            ?: error("Google Drive access token missing")
    }

    @Suppress("DEPRECATION")
    suspend fun clearCachedToken(context: Context, accessToken: String) {
        if (accessToken.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching { GoogleAuthUtil.clearToken(context.applicationContext, accessToken) }
        }
    }

    /** Returns the stored backup file, or null when no backup exists yet. */
    suspend fun read(accessToken: String): DriveFile? = withContext(Dispatchers.IO) {
        val fileId = findFileId(accessToken) ?: return@withContext null
        DriveFile(fileId, downloadFileContent(fileId, accessToken))
    }

    /** Creates or updates the backup file. Returns the Drive file id. */
    suspend fun write(accessToken: String, fileId: String?, payloadJson: String): String =
        withContext(Dispatchers.IO) {
            val boundary = "dispensa_drive_${UUID.randomUUID().toString().replace("-", "")}"
            val metadataJson = JSONObject().apply {
                put("name", FILE_NAME)
                if (fileId == null) put("parents", JSONArray().put("appDataFolder"))
                put("mimeType", "application/json")
            }.toString()

            val bodyText = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadataJson).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(payloadJson).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }
            val bodyBytes = bodyText.toByteArray(Charsets.UTF_8)
            val url = if (fileId == null) UPLOAD_ENDPOINT
            else "https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=multipart&fields=id"

            val conn = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
                requestMethod = if (fileId == null) "POST" else "PATCH"
                doOutput = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                setRequestProperty("Content-Length", bodyBytes.size.toString())
                setFixedLengthStreamingMode(bodyBytes.size)
            }
            try {
                conn.outputStream.use { it.write(bodyBytes) }
                val code = conn.responseCode
                val response = readResponseBody(conn, code)
                if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    throw DriveUnauthorizedException("Drive upload unauthorized (401): $response")
                }
                if (code == HttpURLConnection.HTTP_NOT_FOUND && fileId != null) {
                    return@withContext write(accessToken, null, payloadJson)
                }
                if (code !in 200..299) {
                    throw IOException("Drive upload failed ($code): $response")
                }
                runCatching { JSONObject(response).optString("id") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: fileId
                    ?: error("Drive upload returned no file id")
            } finally {
                conn.disconnect()
            }
        }

    private fun findFileId(accessToken: String): String? {
        val q = URLEncoder.encode("name='$FILE_NAME' and trashed=false", "UTF-8")
        val url = "$FILES_ENDPOINT?spaces=appDataFolder&q=$q&orderBy=createdTime&fields=files(id,name)&pageSize=1"
        val conn = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return try {
            val code = conn.responseCode
            val body = readResponseBody(conn, code)
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                throw DriveUnauthorizedException("Drive list unauthorized (401): $body")
            }
            if (code !in 200..299) {
                throw IOException("Drive list failed ($code): $body")
            }
            val files = JSONObject(body).optJSONArray("files")
            if (files != null && files.length() > 0) {
                files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadFileContent(fileId: String, accessToken: String): String {
        val url = "$FILES_ENDPOINT/$fileId?alt=media"
        val conn = (URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        return try {
            val code = conn.responseCode
            val body = readResponseBody(conn, code)
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                throw DriveUnauthorizedException("Drive download unauthorized (401): $body")
            }
            if (code !in 200..299) {
                throw IOException("Drive download failed ($code): $body")
            }
            body
        } finally {
            conn.disconnect()
        }
    }

    private fun readResponseBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
    }
}
