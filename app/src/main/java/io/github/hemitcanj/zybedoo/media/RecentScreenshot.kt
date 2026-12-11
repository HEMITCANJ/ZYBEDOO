package io.github.hemitcanj.zybedoo.media

import android.content.ContentResolver
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/**
 * 读取「端口启用后最近 30s 内」的图片（用户截取的配对码弹窗截图）。
 * 优化：
 *  - 过滤 MediaStore IS_PENDING（部分机型截图入库有延迟标记）
 *  - 降采样上限 3000px，避免平板 4K+ 截图 OOM
 *  - 返回缩放比例，供 OCR 前将校准坐标换算到实际像素
 *  - contentResolver 流式读取，兼容分区存储（DATA 路径不可读的机型）
 */
object RecentScreenshot {

    private const val WINDOW_MS = 30_000L
    private const val MAX_DIM = 3000

    /** 截图 + 相对原始分辨率的缩放比例（用于换算校准坐标）。 */
    data class Shot(val bitmap: Bitmap, val scaleX: Float, val scaleY: Float)

    /** 查找 [sinceMs] 之后、30 秒窗口内最新的一张图片。 */
    fun latestWithinWindow(resolver: ContentResolver, sinceMs: Long): Shot? {
        val now = System.currentTimeMillis()
        val windowStart = maxOf(sinceMs, now - WINDOW_MS)
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        var selection =
            "(${MediaStore.MediaColumns.DATE_TAKEN} >= ? OR " +
                "${MediaStore.MediaColumns.DATE_ADDED} >= ? OR " +
                "${MediaStore.MediaColumns.DATE_MODIFIED} >= ?)"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection += " AND ${MediaStore.MediaColumns.IS_PENDING}=0"
        }
        val args = arrayOf(
            windowStart.toString(),
            (windowStart / 1000).toString(),
            (windowStart / 1000).toString()
        )

        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            args,
            "${MediaStore.MediaColumns.DATE_TAKEN} DESC, " +
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeIdx) ?: continue
                if (!mime.startsWith("image/")) continue
                val uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    cursor.getLong(idIdx)
                )
                decode(resolver, uri)?.let { return it }
            }
        }
        return null
    }

    private fun decode(resolver: ContentResolver, uri: Uri): Shot? = try {
        // 读取原始尺寸
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // 计算降采样（2 的幂），使最长边 <= MAX_DIM
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (maxDim / sample > MAX_DIM) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream, null,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } ?: return null
        Shot(
            bitmap = bitmap,
            scaleX = bitmap.width.toFloat() / bounds.outWidth,
            scaleY = bitmap.height.toFloat() / bounds.outHeight
        )
    } catch (_: Exception) {
        null
    }
}
