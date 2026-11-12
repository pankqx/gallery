package com.pankqx.gallery.data

import android.net.Uri
import java.io.File

/** A single photo, either from the MediaStore (content://) or a plain file (file://). */
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val path: String?,
    val dateTaken: Long,
    val size: Long,
    val width: Int,
    val height: Int,
    val mime: String?,
    val bucketId: Long,
    val bucketName: String,
) {
    val isMediaStore: Boolean get() = uri.scheme == "content"
}

data class PhotoSection(val key: String, val label: String, val items: List<MediaItem>)

data class Album(
    val id: Long,
    val name: String,
    val cover: MediaItem,
    val items: List<MediaItem>,
)

enum class FileType { FOLDER, IMAGE, VIDEO, AUDIO, DOCUMENT, ARCHIVE, APK, OTHER;

    companion object {
        private val images = setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "dng")
        private val videos = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v")
        private val audio = setOf("mp3", "wav", "m4a", "aac", "flac", "ogg", "opus", "amr")
        private val docs = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv",
            "odt", "ods", "odp", "rtf", "md", "epub", "json", "xml", "html"
        )
        private val archives = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
        private val apks = setOf("apk", "apks", "xapk")

        fun of(name: String, isDirectory: Boolean): FileType {
            if (isDirectory) return FOLDER
            val ext = name.substringAfterLast('.', "").lowercase()
            return when (ext) {
                in images -> IMAGE
                in videos -> VIDEO
                in audio -> AUDIO
                in docs -> DOCUMENT
                in archives -> ARCHIVE
                in apks -> APK
                else -> OTHER
            }
        }

        val documentExtensions get() = docs
        val archiveExtensions get() = archives
        val apkExtensions get() = apks
    }
}

data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val childCount: Int,
    val type: FileType,
) {
    val file: File get() = File(path)
}

data class StorageRoot(
    val name: String,
    val dir: File,
    val total: Long,
    val free: Long,
    val removable: Boolean,
) {
    val used: Long get() = (total - free).coerceAtLeast(0)
    val fraction: Float get() = if (total > 0) used.toFloat() / total else 0f
}

enum class FileCategory(val label: String) {
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents"),
    ARCHIVES("Archives"),
    APKS("APKs"),
}

enum class SortMode(val label: String) {
    NAME("Name"),
    NEWEST("Newest first"),
    LARGEST("Largest first"),
}

sealed interface FilesLocation {
    data object Home : FilesLocation
    data class Folder(val dir: File, val root: StorageRoot) : FilesLocation
    data class Category(val category: FileCategory) : FilesLocation
}
