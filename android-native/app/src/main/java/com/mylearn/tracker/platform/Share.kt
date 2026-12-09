package com.mylearn.tracker.platform

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Hands files and text to other apps through the share sheet (mobile/src/platform/share.ts). */
object Share {
    private fun shareDir(context: Context): File = File(context.cacheDir, "share").apply { mkdirs() }

    /** Writes [content] to a file named [fileName] and opens the share sheet for it. Main thread only for the start. */
    fun textFile(context: Context, fileName: String, content: String, mime: String) {
        val safe = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifEmpty { "export.txt" }
        val file = File(shareDir(context), safe)
        file.writeText(content)
        file(context, file, mime)
    }

    /** Opens the share sheet for a file that is already under the share folder (or copies it there). */
    fun file(context: Context, source: File, mime: String) {
        val dir = shareDir(context)
        val inShareDir = source.parentFile?.canonicalPath == dir.canonicalPath
        val file = if (inShareDir) source else source.copyTo(File(dir, source.name), overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Shares plain text (a link, a quote). */
    fun text(context: Context, text: String, subject: String? = null) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (subject != null) send.putExtra(Intent.EXTRA_SUBJECT, subject)
        context.startActivity(Intent.createChooser(send, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
