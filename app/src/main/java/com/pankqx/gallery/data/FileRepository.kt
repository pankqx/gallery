package com.pankqx.gallery.data

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object FileRepository {

    fun storageRoots(context: Context): List<StorageRoot> {
        val roots = mutableListOf<StorageRoot>()
        root("Internal storage", Environment.getExternalStorageDirectory(), false)?.let { roots += it }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sm = context.getSystemService(StorageManager::class.java)
                sm?.storageVolumes?.filter { it.isRemovable }?.forEach { v ->
                    val dir = v.directory ?: return@forEach
                    root(v.getDescription(context) ?: "SD card", dir, true)?.let { roots += it }
                }
            } else {
                context.getExternalFilesDirs(null).drop(1).filterNotNull().forEach { f ->
                    val rootPath = f.absolutePath.substringBefore("/Android/data")
                    root("SD card", File(rootPath), true)?.let { roots += it }
                }
            }
        } catch (_: Exception) {
        }
        return roots
    }

    private fun root(name: String, dir: File, removable: Boolean): StorageRoot? = try {
        val stat = StatFs(dir.absolutePath)
        StorageRoot(name, dir, stat.totalBytes, stat.availableBytes, removable)
    } catch (_: Exception) {
        null
    }

    suspend fun list(dir: File, showHidden: Boolean, sort: SortMode): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val files = dir.listFiles() ?: return@withContext emptyList()
            val entries = files
                .filter { showHidden || !it.name.startsWith(".") }
                .map { f ->
                    val isDir = f.isDirectory
                    FileEntry(
                        path = f.absolutePath,
                        name = f.name,
                        isDirectory = isDir,
                        size = if (isDir) 0L else f.length(),
                        lastModified = f.lastModified(),
                        childCount = if (isDir) {
                            f.list()?.count { showHidden || !it.startsWith(".") } ?: 0
                        } else 0,
                        type = FileType.of(f.name, isDir),
                    )
                }
            val bySort: Comparator<FileEntry> = when (sort) {
                SortMode.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                SortMode.NEWEST -> compareByDescending { it.lastModified }
                SortMode.LARGEST -> compareByDescending<FileEntry> { it.size }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            }
            entries.sortedWith(compareBy<FileEntry> { !it.isDirectory }.then(bySort))
        }

    @Suppress("DEPRECATION")
    suspend fun queryCategory(context: Context, category: FileCategory): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val uri = MediaStore.Files.getContentUri("external")
            val data = MediaStore.Files.FileColumns.DATA
            val type = MediaStore.Files.FileColumns.MEDIA_TYPE
            fun likeAny(exts: Collection<String>): Pair<String, Array<String>> =
                exts.joinToString(" OR ", "(", ")") { "$data LIKE ?" } to
                    exts.map { "%.$it" }.toTypedArray()

            val (selection, args) = when (category) {
                FileCategory.IMAGES -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString())
                FileCategory.VIDEOS -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
                FileCategory.AUDIO -> "$type=?" to arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO.toString())
                FileCategory.DOCUMENTS -> likeAny(FileType.documentExtensions)
                FileCategory.ARCHIVES -> likeAny(FileType.archiveExtensions)
                FileCategory.APKS -> likeAny(FileType.apkExtensions)
            }
            val projection = arrayOf(
                data,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
            )
            val out = ArrayList<FileEntry>()
            try {
                context.contentResolver.query(uri, projection, selection, args, null)?.use { c ->
                    val dCol = c.getColumnIndexOrThrow(data)
                    val sCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                    val mCol = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    while (c.moveToNext()) {
                        val path = c.getString(dCol) ?: continue
                        val name = path.substringAfterLast('/')
                        out += FileEntry(
                            path = path,
                            name = name,
                            isDirectory = false,
                            size = c.getLong(sCol),
                            lastModified = c.getLong(mCol) * 1000L,
                            childCount = 0,
                            type = FileType.of(name, false),
                        )
                    }
                }
            } catch (_: Exception) {
            }
            out.sortByDescending { it.lastModified }
            out
        }

    suspend fun deleteFile(context: Context, entry: FileEntry): Boolean = withContext(Dispatchers.IO) {
        if (entry.isDirectory) return@withContext false
        val ok = runCatching { File(entry.path).delete() }.getOrDefault(false)
        MediaScannerConnection.scanFile(context, arrayOf(entry.path), null, null)
        ok
    }

    fun mimeOf(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun FileEntry.toMediaItem(): MediaItem = MediaItem(
        id = path.hashCode().toLong(),
        uri = Uri.fromFile(File(path)),
        name = name,
        path = path,
        dateTaken = lastModified,
        size = size,
        width = 0,
        height = 0,
        mime = mimeOf(name),
        bucketId = 0L,
        bucketName = File(path).parentFile?.name ?: "",
    )

    /** Handy shortcuts that exist on most phones. */
    fun quickAccess(): List<Pair<String, File>> {
        val base = Environment.getExternalStorageDirectory()
        val candidates = listOf(
            "Camera" to File(base, "DCIM/Camera"),
            "Screenshots" to File(base, "Pictures/Screenshots"),
            "Screenshots" to File(base, "DCIM/Screenshots"),
            "Downloads" to File(base, Environment.DIRECTORY_DOWNLOADS),
            "Documents" to File(base, Environment.DIRECTORY_DOCUMENTS),
            "Pictures" to File(base, Environment.DIRECTORY_PICTURES),
            "Music" to File(base, Environment.DIRECTORY_MUSIC),
            "Movies" to File(base, Environment.DIRECTORY_MOVIES),
            "WhatsApp" to File(base, "Android/media/com.whatsapp/WhatsApp/Media"),
        )
        return candidates.filter { it.second.isDirectory }.distinctBy { it.first }
    }
}
