package com.example.data.repository

import android.content.Context
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.model.StreamUrlInspector
import com.example.network.NetworkClient
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import okhttp3.Request

enum class DownloadStatus {
  QUEUED,
  DOWNLOADING,
  COMPLETED,
  FAILED,
}

class DownloadRepository(
  private val context: Context,
  private val downloadDao: DownloadDao,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val activeJobs = ConcurrentHashMap<String, Job>()

  val downloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeDownloads()

  fun enqueueDownload(
    mediaId: String,
    providerId: String,
    providerName: String,
    title: String,
    subtitle: String,
    posterUrl: String?,
    source: StreamSource,
  ): Result<String> {
    val validUrl = StreamUrlInspector.validateHttpsStreamUrl(source.url)
      .getOrElse { return Result.failure(it) }

    val detected = StreamUrlInspector.detectFormat(validUrl, source.format)
    if (detected == StreamFormat.HLS || detected == StreamFormat.DASH) {
      return Result.failure(
        IllegalArgumentException("Only direct MP4 streams can be downloaded for offline playback. Switch to an MP4 source first.")
      )
    }

    val downloadId = "${providerId}::${mediaId}::${source.id}"
    activeJobs[downloadId]?.cancel()

    val job = scope.launch {
      val downloadsDir = File(context.filesDir, "downloads").apply { mkdirs() }
      val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
      val outFile = File(downloadsDir, "${safeName}_${downloadId.hashCode().toUInt()}.mp4")
      val now = System.currentTimeMillis()

      downloadDao.upsertDownload(
        DownloadEntity(
          downloadId = downloadId,
          mediaId = mediaId,
          providerId = providerId,
          providerName = providerName,
          title = title,
          subtitle = subtitle,
          posterUrl = posterUrl,
          sourceUrl = validUrl,
          localFilePath = outFile.absolutePath,
          status = DownloadStatus.DOWNLOADING.name,
          progressPercent = 0,
          downloadedBytes = 0L,
          totalBytes = 0L,
          errorMessage = null,
          createdAt = now,
        )
      )

      try {
        val req = Request.Builder()
          .url(validUrl)
          .header("User-Agent", "MyStream-Android/1.0")
          .build()

        NetworkClient.okHttpClient.newCall(req).execute().use { response ->
          if (!response.isSuccessful) {
            throw IllegalStateException("Download failed with HTTP ${response.code}")
          }
          val body = response.body ?: throw IllegalStateException("Empty download response")
          val totalBytes = body.contentLength().coerceAtLeast(0L)
          var downloaded = 0L
          var lastReportedPercent = -1

          body.byteStream().use { input ->
            FileOutputStream(outFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read
                val pct = if (totalBytes > 0L) ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99) else 0
                if (pct != lastReportedPercent && (pct % 5 == 0 || pct == 99)) {
                  lastReportedPercent = pct
                  downloadDao.upsertDownload(
                    DownloadEntity(
                      downloadId = downloadId,
                      mediaId = mediaId,
                      providerId = providerId,
                      providerName = providerName,
                      title = title,
                      subtitle = subtitle,
                      posterUrl = posterUrl,
                      sourceUrl = validUrl,
                      localFilePath = outFile.absolutePath,
                      status = DownloadStatus.DOWNLOADING.name,
                      progressPercent = pct,
                      downloadedBytes = downloaded,
                      totalBytes = totalBytes,
                      errorMessage = null,
                      createdAt = now,
                    )
                  )
                }
              }
            }
          }

          downloadDao.upsertDownload(
            DownloadEntity(
              downloadId = downloadId,
              mediaId = mediaId,
              providerId = providerId,
              providerName = providerName,
              title = title,
              subtitle = subtitle,
              posterUrl = posterUrl,
              sourceUrl = validUrl,
              localFilePath = outFile.absolutePath,
              status = DownloadStatus.COMPLETED.name,
              progressPercent = 100,
              downloadedBytes = downloaded,
              totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
              errorMessage = null,
              createdAt = now,
            )
          )
        }
      } catch (ce: CancellationException) {
        outFile.delete()
        throw ce
      } catch (e: Exception) {
        outFile.delete()
        downloadDao.upsertDownload(
          DownloadEntity(
            downloadId = downloadId,
            mediaId = mediaId,
            providerId = providerId,
            providerName = providerName,
            title = title,
            subtitle = subtitle,
            posterUrl = posterUrl,
            sourceUrl = validUrl,
            localFilePath = null,
            status = DownloadStatus.FAILED.name,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = 0L,
            errorMessage = e.message ?: "Download failed.",
            createdAt = now,
          )
        )
      } finally {
        activeJobs.remove(downloadId)
      }
    }

    activeJobs[downloadId] = job
    return Result.success(downloadId)
  }

  suspend fun deleteDownload(downloadId: String) {
    activeJobs.remove(downloadId)?.cancel()
    val entity = downloadDao.getDownloadById(downloadId)
    entity?.localFilePath?.let { path ->
      runCatching { File(path).delete() }
    }
    downloadDao.deleteDownload(downloadId)
  }

  suspend fun clearAllDownloads() {
    activeJobs.values.forEach { it.cancel() }
    activeJobs.clear()
    runCatching { File(context.filesDir, "downloads").deleteRecursively() }
    downloadDao.clearAll()
  }
}
