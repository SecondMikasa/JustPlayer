package xyz.mpv.rex.database.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import xyz.mpv.rex.database.dao.LockedMediaDao
import xyz.mpv.rex.database.dao.LockedRecentlyPlayedDao
import xyz.mpv.rex.database.entities.LockedMediaEntity
import xyz.mpv.rex.database.entities.LockedRecentlyPlayedEntity
import xyz.mpv.rex.domain.media.model.Video
import xyz.mpv.rex.utils.media.MediaFormatter
import xyz.mpv.rex.utils.storage.FileTypeUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

class LockedFolderRepository(
  private val context: Context,
  private val lockedMediaDao: LockedMediaDao,
  private val lockedRecentlyPlayedDao: LockedRecentlyPlayedDao,
) {
  companion object {
    private const val TAG = "LockedFolderRepository"
    const val VAULT_DIR_NAME = ".justplayer_vault"
    private const val VIDEOS_SUBDIR = "videos"
    private const val AUDIO_SUBDIR = "audio"
  }

  /**
   * Returns the persistent vault root directory.
   * Uses `/storage/emulated/0/.justplayer_vault/` so files survive app uninstall/reinstall,
   * falling back to `filesDir/.justplayer_vault` if external storage is unavailable.
   */
  fun getVaultRootDir(): File {
    val external = Environment.getExternalStorageDirectory()
    val root = if (external != null && (external.canWrite() || external.exists())) {
      File(external, VAULT_DIR_NAME)
    } else {
      File(context.filesDir, VAULT_DIR_NAME)
    }
    ensureVaultStructure(root)
    return root
  }

  private fun ensureVaultStructure(root: File) {
    if (!root.exists()) root.mkdirs()
    val noMedia = File(root, ".nomedia")
    if (!noMedia.exists()) {
      runCatching { noMedia.createNewFile() }
    }
    val videosDir = File(root, VIDEOS_SUBDIR)
    if (!videosDir.exists()) videosDir.mkdirs()
    val audioDir = File(root, AUDIO_SUBDIR)
    if (!audioDir.exists()) audioDir.mkdirs()
  }

  fun observeVideos(): Flow<List<LockedMediaEntity>> = lockedMediaDao.observeVideos()

  fun observeAudio(): Flow<List<LockedMediaEntity>> = lockedMediaDao.observeAudio()

  fun observeRecentlyPlayed(): Flow<List<LockedRecentlyPlayedEntity>> =
    lockedRecentlyPlayedDao.observeAll()

  fun observeVideoCount(): Flow<Int> = lockedMediaDao.observeVideoCount()

  fun observeAudioCount(): Flow<Int> = lockedMediaDao.observeAudioCount()

  fun isVaultPath(path: String): Boolean = path.contains(VAULT_DIR_NAME)

  /**
   * Moves a list of [Video] items from public storage into the persistent vault.
   * Returns the number of items successfully moved.
   */
  suspend fun lockVideos(videos: List<Video>): Int = withContext(Dispatchers.IO) {
    val root = getVaultRootDir()
    var movedCount = 0
    for (video in videos) {
      val sourceFile = File(video.path)
      if (!sourceFile.exists() || !sourceFile.isFile) continue
      val isAudio = video.isAudio || FileTypeUtils.isAudioFile(sourceFile)
      val targetDir = File(root, if (isAudio) AUDIO_SUBDIR else VIDEOS_SUBDIR)
      val targetFile = uniqueDestinationFile(targetDir, sourceFile.name)

      val moved = moveFile(sourceFile, targetFile)
      if (moved) {
        unindexFromMediaStore(sourceFile.absolutePath)
        val entity = LockedMediaEntity(
          vaultPath = targetFile.absolutePath,
          originalPath = sourceFile.absolutePath,
          displayName = video.displayName.ifBlank { sourceFile.name },
          mediaType = if (isAudio) "audio" else "video",
          duration = video.duration,
          fileSize = targetFile.length(),
          width = video.width,
          height = video.height,
          mimeType = video.mimeType,
          artist = video.artist,
          album = video.album,
          dateAdded = video.dateAdded,
          dateLocked = System.currentTimeMillis(),
        )
        lockedMediaDao.insert(entity)
        movedCount++
      }
    }
    movedCount
  }

  /**
   * Imports a content URI (from system file picker) into the persistent vault.
   */
  suspend fun importUriToVault(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    runCatching {
      val root = getVaultRootDir()
      val fileName = queryDisplayName(uri) ?: "media_${System.currentTimeMillis()}"
      val mimeType = context.contentResolver.getType(uri) ?: ""
      val isAudio = mimeType.startsWith("audio/") || FileTypeUtils.isAudioFile(File(fileName))
      val targetDir = File(root, if (isAudio) AUDIO_SUBDIR else VIDEOS_SUBDIR)
      val targetFile = uniqueDestinationFile(targetDir, fileName)

      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(targetFile).use { output ->
          input.copyTo(output)
        }
      } ?: return@withContext false

      val meta = extractMetadata(targetFile, isAudio)
      val entity = LockedMediaEntity(
        vaultPath = targetFile.absolutePath,
        originalPath = "",
        displayName = fileName,
        mediaType = if (isAudio) "audio" else "video",
        duration = meta.duration,
        fileSize = targetFile.length(),
        width = meta.width,
        height = meta.height,
        mimeType = mimeType,
        artist = meta.artist,
        album = meta.album,
        dateAdded = targetFile.lastModified(),
        dateLocked = System.currentTimeMillis(),
      )
      lockedMediaDao.insert(entity)
      true
    }.getOrElse { e ->
      Log.e(TAG, "Failed to import URI to vault: $uri", e)
      false
    }
  }

  /**
   * Restores [items] from the vault back to their original folder (or Movies/Music fallback)
   * and re-indexes them in MediaStore.
   */
  suspend fun restoreItems(items: List<LockedMediaEntity>): Int = withContext(Dispatchers.IO) {
    var restoredCount = 0
    val restoredPaths = mutableListOf<String>()
    for (item in items) {
      val vaultFile = File(item.vaultPath)
      if (!vaultFile.exists()) {
        lockedMediaDao.deleteById(item.id)
        lockedRecentlyPlayedDao.deleteByVaultPath(item.vaultPath)
        continue
      }

      val destDir = determineRestoreDirectory(item)
      if (!destDir.exists()) destDir.mkdirs()
      val destFile = uniqueDestinationFile(destDir, item.displayName.ifBlank { vaultFile.name })

      if (moveFile(vaultFile, destFile)) {
        lockedMediaDao.deleteById(item.id)
        lockedRecentlyPlayedDao.deleteByVaultPath(item.vaultPath)
        restoredPaths.add(destFile.absolutePath)
        restoredCount++
      }
    }
    if (restoredPaths.isNotEmpty()) {
      MediaScannerConnection.scanFile(context, restoredPaths.toTypedArray(), null, null)
    }
    restoredCount
  }

  /**
   * Permanently deletes [items] from disk and the vault database.
   */
  suspend fun deletePermanently(items: List<LockedMediaEntity>): Int = withContext(Dispatchers.IO) {
    var deletedCount = 0
    for (item in items) {
      val file = File(item.vaultPath)
      val deleted = !file.exists() || file.delete()
      if (deleted) {
        lockedMediaDao.deleteById(item.id)
        lockedRecentlyPlayedDao.deleteByVaultPath(item.vaultPath)
        deletedCount++
      }
    }
    deletedCount
  }

  /**
   * Records playback of a locked media file exclusively into [LockedRecentlyPlayedDao].
   */
  suspend fun recordRecentlyPlayed(
    vaultPath: String,
    fileName: String,
    duration: Long,
    lastPosition: Long = 0L,
    isAudio: Boolean = false,
  ) = withContext(Dispatchers.IO) {
    val mediaItem = lockedMediaDao.getByVaultPath(vaultPath)
    lockedRecentlyPlayedDao.deleteByVaultPath(vaultPath)
    lockedRecentlyPlayedDao.insert(
      LockedRecentlyPlayedEntity(
        mediaId = mediaItem?.id ?: 0L,
        vaultPath = vaultPath,
        displayName = mediaItem?.displayName ?: fileName,
        isAudio = mediaItem?.mediaType == "audio" || isAudio,
        duration = if (duration > 0) duration else (mediaItem?.duration ?: 0L),
        lastPosition = lastPosition,
        timestamp = System.currentTimeMillis(),
      )
    )
  }

  suspend fun clearRecentlyPlayed() = withContext(Dispatchers.IO) {
    lockedRecentlyPlayedDao.clearAll()
  }

  /**
   * Reconciles the database with files present in `/.justplayer_vault/`.
   * Crucial after app uninstall & reinstall: discovers preserved media files on disk,
   * extracts metadata, and inserts them into the fresh database automatically.
   */
  suspend fun reconcileVault() = withContext(Dispatchers.IO) {
    val root = getVaultRootDir()
    val existingEntries = lockedMediaDao.getAll().associateBy { it.vaultPath }
    val discoveredPaths = mutableSetOf<String>()

    val scanDirs = listOf(
      File(root, VIDEOS_SUBDIR) to false,
      File(root, AUDIO_SUBDIR) to true,
    )

    for ((dir, isAudio) in scanDirs) {
      val files = dir.listFiles() ?: continue
      for (file in files) {
        if (!file.isFile || file.name.startsWith(".")) continue
        val path = file.absolutePath
        discoveredPaths.add(path)
        if (!existingEntries.containsKey(path)) {
          val meta = extractMetadata(file, isAudio)
          lockedMediaDao.insert(
            LockedMediaEntity(
              vaultPath = path,
              originalPath = "",
              displayName = file.name,
              mediaType = if (isAudio) "audio" else "video",
              duration = meta.duration,
              fileSize = file.length(),
              width = meta.width,
              height = meta.height,
              mimeType = if (isAudio) "audio/*" else "video/*",
              artist = meta.artist,
              album = meta.album,
              dateAdded = file.lastModified(),
              dateLocked = file.lastModified(),
            )
          )
        }
      }
    }

    // Prune stale DB rows whose files were deleted externally
    for ((path, entity) in existingEntries) {
      if (!discoveredPaths.contains(path) && !File(path).exists()) {
        lockedMediaDao.deleteById(entity.id)
        lockedRecentlyPlayedDao.deleteByVaultPath(path)
      }
    }
  }

  private fun determineRestoreDirectory(item: LockedMediaEntity): File {
    if (item.originalPath.isNotBlank()) {
      val parent = File(item.originalPath).parentFile
      if (parent != null && (parent.exists() || parent.mkdirs()) && parent.canWrite()) {
        return parent
      }
    }
    val type = if (item.mediaType == "audio") Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
    return Environment.getExternalStoragePublicDirectory(type)
  }

  private fun uniqueDestinationFile(dir: File, fileName: String): File {
    var candidate = File(dir, fileName)
    if (!candidate.exists()) return candidate
    val base = fileName.substringBeforeLast('.', fileName)
    val ext = fileName.substringAfterLast('.', "")
    var index = 1
    while (candidate.exists()) {
      val numbered = if (ext.isNotEmpty()) "${base}_$index.$ext" else "${base}_$index"
      candidate = File(dir, numbered)
      index++
    }
    return candidate
  }

  private fun moveFile(source: File, dest: File): Boolean {
    if (source.renameTo(dest)) return true
    return try {
      FileInputStream(source).use { input ->
        FileOutputStream(dest).use { output ->
          input.copyTo(output)
        }
      }
      source.delete()
    } catch (e: Exception) {
      Log.e(TAG, "Failed to move file from ${source.absolutePath} to ${dest.absolutePath}", e)
      dest.delete()
      false
    }
  }

  private fun unindexFromMediaStore(path: String) {
    runCatching {
      MediaScannerConnection.scanFile(context, arrayOf(path), null, null)
    }
  }

  private fun queryDisplayName(uri: Uri): String? {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx != -1) cursor.getString(idx) else null
        } else null
      }
    }.getOrNull()
  }

  private data class ExtractedMeta(
    val duration: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val artist: String = "",
    val album: String = "",
  )

  private fun extractMetadata(file: File, isAudio: Boolean): ExtractedMeta {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
      val width = if (isAudio) 0 else retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
      val height = if (isAudio) 0 else retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
      val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
      val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
      ExtractedMeta(duration, width, height, artist, album)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to extract metadata for ${file.name}", e)
      ExtractedMeta()
    } finally {
      runCatching { retriever.release() }
    }
  }

  fun LockedMediaEntity.toVideo(): Video {
    val isAudio = mediaType == "audio"
    val resolution = if (!isAudio && width > 0 && height > 0) "${width}x${height}" else ""
    return Video(
      id = id,
      title = displayName.substringBeforeLast('.'),
      displayName = displayName,
      path = vaultPath,
      uri = Uri.fromFile(File(vaultPath)),
      duration = duration,
      durationFormatted = MediaFormatter.formatDuration(duration),
      size = fileSize,
      sizeFormatted = MediaFormatter.formatFileSize(fileSize),
      dateModified = dateLocked,
      dateAdded = dateAdded,
      mimeType = mimeType.ifBlank { if (isAudio) "audio/*" else "video/*" },
      bucketId = "locked_vault",
      bucketDisplayName = "Locked Folder",
      width = width,
      height = height,
      fps = 0f,
      resolution = resolution,
      isAudio = isAudio,
      artist = artist,
      album = album,
    )
  }
}
