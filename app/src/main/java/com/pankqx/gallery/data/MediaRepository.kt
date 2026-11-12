package com.pankqx.gallery.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MediaRepository(private val context: Context) {

    @Suppress("DEPRECATION")
    suspend fun loadPhotos(): List<MediaItem> = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        )
        val result = ArrayList<MediaItem>()
        try {
            context.contentResolver.query(collection, projection, null, null, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val wCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val bIdCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                val bNameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val taken = c.getLong(takenCol)
                    val date = if (taken > 0) taken else c.getLong(addedCol) * 1000L
                    val path = c.getString(dataCol)
                    result += MediaItem(
                        id = id,
                        uri = ContentUris.withAppendedId(collection, id),
                        name = c.getString(nameCol) ?: path?.substringAfterLast('/') ?: "Photo",
                        path = path,
                        dateTaken = date,
                        size = c.getLong(sizeCol),
                        width = c.getInt(wCol),
                        height = c.getInt(hCol),
                        mime = c.getString(mimeCol),
                        bucketId = c.getLong(bIdCol),
                        bucketName = c.getString(bNameCol)
                            ?: path?.let { File(it).parentFile?.name } ?: "Other",
                    )
                }
            }
        } catch (_: Exception) {
        }
        result.sortByDescending { it.dateTaken }
        result
    }

    fun buildSections(items: List<MediaItem>): List<PhotoSection> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        return items
            .groupBy { Instant.ofEpochMilli(it.dateTaken).atZone(zone).toLocalDate() }
            .map { (date, list) -> PhotoSection(date.toString(), sectionLabel(date, today), list) }
    }

    fun buildAlbums(items: List<MediaItem>): List<Album> =
        items.groupBy { it.bucketId }
            .map { (id, list) -> Album(id, list.first().bucketName, list.first(), list) }
            .sortedWith(
                compareByDescending<Album> { it.name.equals("Camera", ignoreCase = true) }
                    .thenByDescending { it.cover.dateTaken }
            )

    /** Deletes a photo. Returns true when it is gone. */
    suspend fun delete(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        var ok = false
        item.path?.let { p ->
            val f = File(p)
            if (f.exists()) ok = runCatching { f.delete() }.getOrDefault(false)
        }
        if (item.isMediaStore) {
            runCatching {
                if (context.contentResolver.delete(item.uri, null, null) > 0) ok = true
            }
        }
        item.path?.let { MediaScannerConnection.scanFile(context, arrayOf(it), null, null) }
        ok
    }

    companion object {
        private val dayFmt = DateTimeFormatter.ofPattern("EEE, d MMM")
        private val yearFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

        fun sectionLabel(date: LocalDate, today: LocalDate): String = when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> date.format(dayFmt)
            else -> date.format(yearFmt)
        }
    }
}
