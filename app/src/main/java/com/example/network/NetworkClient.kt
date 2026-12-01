package com.example.network

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Shared OkHttp client configured with strict timeouts, HTTPS validation,
 * and bounded payload sizes to guard against oversized or malicious responses.
 */
object NetworkClient {
  private const val MAX_JSON_BYTES = 5L * 1024L * 1024L // 5 MB cap

  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun validateHttpsUrl(rawUrl: String): Result<String> {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
      return Result.failure(IllegalArgumentException("Please enter a repository URL or shortcode."))
    }
    if (!trimmed.startsWith("https://", ignoreCase = true)) {
      return Result.failure(
        IllegalArgumentException("Only HTTPS URLs are permitted (must start with https://).")
      )
    }
    val parsed = trimmed.toHttpUrlOrNull()
      ?: return Result.failure(IllegalArgumentException("The repository URL format is invalid."))
    if (parsed.host.isBlank()) {
      return Result.failure(IllegalArgumentException("Repository URL is missing a valid host."))
    }
    return Result.success(parsed.toString())
  }

  suspend fun fetchJsonText(url: String): Result<String> = withContext(Dispatchers.IO) {
    val validated = validateHttpsUrl(url).getOrElse { return@withContext Result.failure(it) }
    val request =
      Request.Builder()
        .url(validated)
        .header("User-Agent", "MyStream-Android/1.0")
        .header("Accept", "application/json, text/plain;q=0.9")
        .build()

    try {
      okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          return@withContext Result.failure(
            IOException("Server returned HTTP ${response.code} (${response.message}).")
          )
        }
        val body = response.body
          ?: return@withContext Result.failure(IOException("Empty response body from server."))
        val contentLength = body.contentLength()
        if (contentLength > MAX_JSON_BYTES) {
          return@withContext Result.failure(
            IOException("Manifest exceeds maximum allowed size of 5 MB.")
          )
        }
        val source = body.source()
        source.request(MAX_JSON_BYTES + 1)
        if (source.buffer.size > MAX_JSON_BYTES) {
          return@withContext Result.failure(
            IOException("Manifest payload is too large (over 5 MB).")
          )
        }
        Result.success(body.string())
      }
    } catch (_: SocketTimeoutException) {
      Result.failure(IOException("Connection timed out while contacting the repository."))
    } catch (_: UnknownHostException) {
      Result.failure(IOException("Repository host could not be reached. Check your connection or URL."))
    } catch (e: IOException) {
      Result.failure(IOException("Network error: ${e.message ?: "Unable to connect."}"))
    } catch (e: Exception) {
      Result.failure(IOException("Unexpected request error: ${e.message ?: "Unknown error."}"))
    }
  }
}
