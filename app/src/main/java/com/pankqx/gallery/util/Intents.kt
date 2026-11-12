package com.pankqx.gallery.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Intents {

    private fun shareableUri(ctx: Context, uri: Uri): Uri =
        if (uri.scheme == "file") {
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(uri.path!!))
        } else uri

    fun share(ctx: Context, uri: Uri, mime: String?) {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, shareableUri(ctx, uri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(send, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(ctx, "Couldn't share this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWith(ctx: Context, uri: Uri, mime: String?) {
        try {
            val view = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(shareableUri(ctx, uri), mime ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(view, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, "No app can open this file", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(ctx, "Couldn't open this file", Toast.LENGTH_SHORT).show()
        }
    }
}

object Fmt {
    private val full = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")
    private val short = DateTimeFormatter.ofPattern("d MMM yyyy")

    fun size(ctx: Context, bytes: Long): String = Formatter.formatShortFileSize(ctx, bytes)

    fun dateTime(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(full)

    fun date(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(short)

    fun count(n: Int, one: String, many: String = one + "s"): String =
        "%,d %s".format(n, if (n == 1) one else many)
}
