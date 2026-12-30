package com.yuyan.imemodule.sticker

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.util.Log

/**
 * 自定义表情包存储：图片/GIF 存在 app 私有目录 filesDir/stickers/。
 * 发送时经 FileProvider 给目标 app 读权限（commitContent）。
 */
object StickerStore {

    private const val DIR_NAME = "stickers"
    val SUPPORTED_EXTENSIONS = setOf("gif", "png", "jpg", "jpeg", "webp", "bmp")

    fun dir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun list(context: Context): List<File> {
        val files = dir(context).listFiles() ?: return emptyList()
        return files.filter { it.isFile && it.extension.lowercase() in SUPPORTED_EXTENSIONS }
            .sortedByDescending { it.lastModified() }
    }

    fun mimeType(file: File): String = when (file.extension.lowercase()) {
        "gif" -> "image/gif"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        else -> "image/*"
    }

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".sticker.fileprovider", file)

    /** 最近发送的自定义表情：文件名列表存 prefs，新发的排最前，上限 30。 */
    fun recordRecent(context: Context, file: File) {
        try {
            val prefs = context.getSharedPreferences("sticker_recent", Context.MODE_PRIVATE)
            val names = (prefs.getString("names", "") ?: "").split("|").filter { it.isNotBlank() }.toMutableList()
            names.remove(file.name); names.add(0, file.name)
            prefs.edit().putString("names", names.take(30).joinToString("|")).apply()
        } catch (e: Exception) { Log.e("StickerStore", "recordRecent failed", e) }
    }

    fun recentFiles(context: Context): List<File> {
        return try {
            val prefs = context.getSharedPreferences("sticker_recent", Context.MODE_PRIVATE)
            (prefs.getString("names", "") ?: "").split("|").filter { it.isNotBlank() }
                .map { File(dir(context), it) }.filter { it.isFile }
        } catch (e: Exception) { emptyList() }
    }

    fun delete(file: File): Boolean = try {
        file.delete()
    } catch (e: Exception) {
        false
    }

    /**
     * 把文件选择器选中的图片复制进私有目录。返回 (成功, 失败) 数量。
     * 扩展名优先取原文件名，其次按 MIME 推断；不支持的类型跳过。
     */
    fun importUris(context: Context, uris: List<Uri>): Pair<Int, Int> {
        var count = 0
        var failed = 0
        val targetDir = dir(context)
        for (uri in uris) {
            try {
                val mime = context.contentResolver.getType(uri)
                if (mime != null && !mime.startsWith("image/")) { failed++; continue }
                val displayName = queryDisplayName(context, uri)
                var ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
                if (ext !in SUPPORTED_EXTENSIONS) {
                    ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase().orEmpty()
                }
                if (ext !in SUPPORTED_EXTENSIONS) ext = "img" // 暂定，落盘后按文件头修正
                val base = (displayName?.substringBeforeLast('.') ?: "sticker")
                    .replace(Regex("[^A-Za-z0-9_\\-\\u4e00-\\u9fff]"), "_")
                    .take(40)
                    .ifBlank { "sticker" }
                var dest = File(targetDir, "${System.currentTimeMillis()}_$base.$ext")
                var suffix = 1
                while (dest.exists()) {
                    dest = File(targetDir, "${System.currentTimeMillis()}_${base}_$suffix.$ext")
                    suffix++
                }
                val input = context.contentResolver.openInputStream(uri)
                if (input == null) { failed++; continue }
                input.use { ins ->
                    FileOutputStream(dest).use { out -> ins.copyTo(out) }
                }
                if (dest.length() > 0) {
                    if (ext == "img") {
                        val real = sniffExtension(dest)
                        if (real != null) {
                            val renamed = File(targetDir, dest.name.removeSuffix(".img") + "." + real)
                            if (dest.renameTo(renamed)) dest = renamed
                        } else {
                            // 文件头认不出也保留为 jpg，避免选了图却添加失败
                            val renamed = File(targetDir, dest.name.removeSuffix(".img") + ".jpg")
                            if (dest.renameTo(renamed)) dest = renamed
                        }
                    }
                    count++
                    Log.i("StickerStore", "imported " + dest.name)
                } else { dest.delete(); failed++ }
            } catch (e: Exception) {
                failed++
                Log.e("StickerStore", "import failed uri=" + uri, e)
            }
        }
        Log.i("StickerStore", "import done ok=" + count + " failed=" + failed + " total=" + uris.size)
        return count to failed
    }

    private fun sniffExtension(file: File): String? = try {
        val head = ByteArray(12)
        val n = file.inputStream().use { it.read(head) }
        when {
            n >= 6 && head[0] == 0x47.toByte() && head[1] == 0x49.toByte() && head[2] == 0x46.toByte() -> "gif"
            n >= 4 && head[0] == 0x89.toByte() && head[1] == 0x50.toByte() -> "png"
            n >= 3 && head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() -> "jpg"
            n >= 12 && head[8] == 0x57.toByte() && head[9] == 0x45.toByte() -> "webp"
            else -> null
        }
    } catch (e: Exception) { null }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: Exception) {
            null
        }
    }
}
