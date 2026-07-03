package ai.maidmatch.utils

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.Locale

/**
 * Stateless file/URI helpers extracted from [ai.maidmatch.base.BaseActivity] (AN-27 god-class
 * reduction). Pure utilities don't belong on the base Activity — only ChatActivity and the
 * overseas upload flow use these — so they live here where they're focused and unit-testable.
 */
object FileUtils {

    /** Extension from a URL/path, without any query string (e.g. "jpg" from ".../a.jpg?x=1"). */
    fun getFileExtension(url: String): String =
        url.substringAfterLast('.', "").substringBefore('?')

    /** The segment after the last '/' (e.g. a file name from a path). */
    fun getSubstringAfterLastSlash(input: String): String =
        input.substringAfterLast('/')

    fun isFileSizeValid(fileSize: Long, maxSizeInMB: Int): Boolean {
        val maxSizeInBytes = maxSizeInMB * 1024 * 1024
        return fileSize <= maxSizeInBytes
    }

    fun getFileSizeFromUri(context: Context, uri: Uri): Long =
        context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L

    fun formatFileSize(sizeInBytes: Long): String {
        if (sizeInBytes < 0) return "Invalid size"

        val kb = sizeInBytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0

        return when {
            gb >= 1 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1 -> String.format(Locale.US, "%.1f KB", kb)
            else -> "$sizeInBytes Bytes"
        }
    }

    /**
     * Resolves a `content://` [uri] to a usable file path by copying it into the app's files dir,
     * returning the copied file's absolute path. Returns null for non-content URIs or on failure.
     */
    fun getRealPathFromUri(context: Context, uri: Uri): String? {
        if (uri.scheme != "content") return null

        val contentResolver: ContentResolver = context.contentResolver
        var filePath: String? = null
        val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val displayNameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (displayNameIndex != -1) {
                    val fileName = it.getString(displayNameIndex)
                    val path = context.filesDir.absolutePath + "/" + fileName
                    filePath = path
                    // Copy the picked file into app-specific storage so we own a stable path.
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        File(path).outputStream().use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                }
            }
        }
        return filePath
    }
}
