package me.domino.fa2.ui.components.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import ddd.platform.file.PlatformDownloadWriteRequest
import ddd.platform.file.PlatformDownloadWriteResult
import ddd.platform.file.rememberPlatformDownloadWriter
import fa2.shared.generated.resources.*
import me.domino.fa2.data.remote.fa.media.AttachmentDownloadResult
import me.domino.fa2.data.remote.fa.media.AttachmentDownloadSource
import me.domino.fa2.data.settings.AppSettingsService
import me.domino.fa2.ui.i18n.appString
import org.koin.compose.koinInject

private const val FA2_DEFAULT_DOWNLOAD_FOLDER = "FA2"

@Composable
actual fun rememberPlatformUrlDownloader():
    suspend (PlatformDownloadRequest) -> PlatformDownloadResult {
  /** 注入附件下载源。 */
  val downloadSource = koinInject<AttachmentDownloadSource>()
  /** 注入全局设置服务。 */
  val settingsService = koinInject<AppSettingsService>()
  /** 注入跨平台下载写入器。 */
  val writeDownload = rememberPlatformDownloadWriter()
  /** 记住平台下载处理函数。 */
  return remember(downloadSource, settingsService, writeDownload) {
    { request ->
      downloadToConfiguredDirectory(request, downloadSource, settingsService, writeDownload)
    }
  }
}

/** 将附件保存到已配置目录（未配置时自动保存到系统默认 Downloads/FA2）。 */
private suspend fun downloadToConfiguredDirectory(
    request: PlatformDownloadRequest,
    downloadSource: AttachmentDownloadSource,
    settingsService: AppSettingsService,
    writeDownload: suspend (PlatformDownloadWriteRequest) -> PlatformDownloadWriteResult,
): PlatformDownloadResult {
  val normalizedUrl = request.downloadUrl.trim()
  if (normalizedUrl.isBlank()) {
    return PlatformDownloadResult.HandledFailure(
        appString(Res.string.missing_attachment_download_url)
    )
  }

  settingsService.ensureLoaded()
  val settings = settingsService.settings.value
  val baseName = buildDownloadFileBaseName(settings, request)
  val provisionalExtension =
      resolveDownloadFileExtension(
          fileNameHint = request.downloadFileNameHint,
          downloadUrl = request.downloadUrl,
          contentType = null,
      )
  val provisionalFileName = composeFileName(baseName, provisionalExtension)
  return when (
      val fetchResult = downloadSource.fetch(url = normalizedUrl, fileName = provisionalFileName)
  ) {
    is AttachmentDownloadResult.Success -> {
      val finalExtension =
          resolveDownloadFileExtension(
              fileNameHint = request.downloadFileNameHint,
              downloadUrl = request.downloadUrl,
              contentType = fetchResult.payload.contentType,
          )
      val finalFileName = composeFileName(baseName, finalExtension)
      val mimeType =
          fetchResult.payload.contentType?.substringBefore(';')?.trim()?.ifBlank { null }
              ?: "application/octet-stream"
      when (
          val writeResult =
              writeDownload(
                  PlatformDownloadWriteRequest(
                      configuredDirectoryPath = settings.downloadSavePath.trim(),
                      defaultFolderName = FA2_DEFAULT_DOWNLOAD_FOLDER,
                      relativeDirectories = resolveDownloadRelativeDirectories(settings, request),
                      fileName = finalFileName,
                      mimeType = mimeType,
                      allowMediaIndexing = settings.downloadAllowMediaIndexing,
                      bytes = fetchResult.payload.bytes,
                  )
              )
      ) {
        is PlatformDownloadWriteResult.Saved -> PlatformDownloadResult.Saved
        is PlatformDownloadWriteResult.Failure -> saveFailed(writeResult.message)
      }
    }

    is AttachmentDownloadResult.Blocked -> saveFailed(fetchResult.reason)

    is AttachmentDownloadResult.Challenge ->
        saveFailed(appString(Res.string.cloudflare_challenge_title))

    is AttachmentDownloadResult.Failed -> saveFailed(fetchResult.message)
  }
}

internal fun buildAndroidTemporaryDownloadName(submissionId: Int, timestampMs: Long): String =
    ".fa2-$submissionId-$timestampMs.part"

/** 构建统一保存失败结果。 */
private suspend fun saveFailed(reason: String): PlatformDownloadResult.HandledFailure =
    PlatformDownloadResult.HandledFailure(appString(Res.string.download_save_failed, reason))
