package io.github.hemitcanj.zybedoo.media

import android.content.ContentResolver
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore

/**
 * 读取「端口启用后最近 30s 内」的图片（用户截取的配对码弹窗截图）。
 * 兼容各机型/平板：走 MediaStore 通用接口，不限定 Screenshots 目录。
 */
object RecentScreenshot {

    private const val WINDOW_MS = 30_000L

    /** 查找 [sinceMs] 之后、30 秒窗口内最新的一张图片并解码为 Bitmap。 */
    fun latestWithinWindow(resolver: ContentResolver, sinceMs: Long): Bitmap? {
        val now = System.currentTimeMillis()
        val windowStart = maxOf(sinceMs, now - WINDOW_MS)
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val selection = (
            "${MediaStore.MediaColumns.DATE_TAKEN} >= ? OR " +
                "${MediaStore.MediaColumns.DATE_ADDED} >= ?"
            )
        val windowStartSec = windowStart / 1000
        val args = arrayOf(windowStart.toString(), windowStartSec.toString())

        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.MediaColumns.DATE_TAKEN} DESC, ${MediaStore.MediaColumns.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeIdx) ?: continue
                if (!mime.startsWith("image/")) continue
                val id = cursor.getLong(idIdx)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id
                )
                val bitmap = decode(resolver, uri) ?: continue
                return bitmap
            }
        }
        return null
    }

    private fun decode(resolver: ContentResolver, uri: android.net.Uri): Bitmap? {
        return try {
            resolver.openInputStream(uri)?.use { stream ->
                // 先只读尺寸，超过 4096 边长的截图降采样，避免大图 OOM
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, opts)
                val maxDim = maxOf(opts.outWidth, opts.outHeight)
                val sample = if (maxDim > 4096) maxDim / 4096 + 1 else 1

                resolver.openInputStream(uri)?.use { s2 ->
                    BitmapFactory.decodeStream(
                        s2, null,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }
}
