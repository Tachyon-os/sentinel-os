package dev.tachyon.sentinel.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings

/** What SEARCH's FILES chips sort a file into. */
enum class FileKind(val title: String) { PHOTO("PHOTOS"), VIDEO("VIDEOS"), AUDIO("AUDIO"), DOCUMENT("DOCUMENTS") }

/** A file whose name matched: where it is, what it is, and what to show beside it. */
data class FoundFile(val uri: Uri, val name: String, val mime: String, val kind: FileKind, val folder: String, val bytes: Long, val modified: Long)

fun kindOf(mime: String) = when {
    mime.startsWith("image/") -> FileKind.PHOTO
    mime.startsWith("video/") -> FileKind.VIDEO
    mime.startsWith("audio/") -> FileKind.AUDIO
    else -> FileKind.DOCUMENT
}

/** "2.4 MB", "96 KB": a file's size the short way. */
fun sizeText(bytes: Long) = when {
    bytes >= 1L shl 30 -> String.format(java.util.Locale.ROOT, "%.1f GB", bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1L shl 20).toDouble())
    else -> "${(bytes / 1024).coerceAtLeast(1)} KB"
}

object FileSearch {
    /** Photos, videos and music: the ordinary media access. */
    val mediaPermissions = if (Build.VERSION.SDK_INT >= 33)
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun media(ctx: Context) = mediaPermissions.any { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Documents, PDFs and downloads need Android's "all files" access; it is asked for only from SEARCH. */
    fun allFiles() = Environment.isExternalStorageManager()

    fun askAllFiles(ctx: Context) = runCatching {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    /** Up to [limit] files whose name holds [q], newest first; with media access only, just photos, videos and audio. */
    fun find(ctx: Context, q: String, limit: Int = 24): List<FoundFile> = runCatching {
        val all = allFiles()
        if (q.length < 2 || !(all || media(ctx))) return emptyList()
        val uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val cols = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.RELATIVE_PATH, MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.DATE_MODIFIED)
        // folders have no MIME type; without all files, only what the media access covers
        val media = "${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE}, ${MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO}, ${MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO})"
        val where = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\' AND ${MediaStore.Files.FileColumns.MIME_TYPE} IS NOT NULL" + if (all) "" else " AND $media"
        val like = "%" + q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        ctx.contentResolver.query(uri, cols, where, arrayOf(like), "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
            buildList {
                while (c.moveToNext() && size < limit) {
                    val mime = c.getString(2) ?: continue
                    add(FoundFile(ContentUris.withAppendedId(uri, c.getLong(0)), c.getString(1) ?: continue, mime, kindOf(mime),
                        c.getString(3)?.trimEnd('/')?.substringAfterLast('/')?.uppercase().orEmpty(), c.getLong(4), c.getLong(5) * 1000))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    fun open(ctx: Context, f: FoundFile) = runCatching {
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(f.uri, f.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    fun share(ctx: Context, f: FoundFile) = runCatching {
        val send = Intent(Intent.ACTION_SEND).setType(f.mime).putExtra(Intent.EXTRA_STREAM, f.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, f.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}
