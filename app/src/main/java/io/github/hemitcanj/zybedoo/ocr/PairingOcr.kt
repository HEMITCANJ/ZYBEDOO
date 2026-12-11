package io.github.hemitcanj.zybedoo.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * 离线 OCR 读取配对码（内置 ML Kit 模型，无需 Google Play Services，各机型/平板可用）。
 * 优先在校准记录的配对码坐标范围内识别，失败则全图识别。
 */
object PairingOcr {

    private val recognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /** 从截图中提取 6 位配对码；[region] 为校准记录的配对码坐标范围（截图像素坐标）。 */
    suspend fun extractCode(bitmap: Bitmap, region: Rect?): String? {
        regionOf(bitmap, region)?.let { cropped ->
            recognize(cropped)?.let { text -> findCode(text)?.let { return it } }
        }
        // 兜底：全图识别
        return recognize(bitmap)?.let { findCode(it) }
    }

    private fun regionOf(bitmap: Bitmap, region: Rect?): Bitmap? {
        if (region == null || region.width() <= 0 || region.height() <= 0) return null
        val r = Rect(
            region.left.coerceIn(0, bitmap.width - 1),
            region.top.coerceIn(0, bitmap.height - 1),
            region.right.coerceIn(0, bitmap.width),
            region.bottom.coerceIn(0, bitmap.height)
        )
        if (r.width() < 4 || r.height() < 4) return null
        return try {
            Bitmap.createBitmap(bitmap, r.left, r.top, r.width(), r.height())
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun recognize(bitmap: Bitmap): String? =
        suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    /** 从识别文本中提取 6 位数字配对码（容忍空格/换行分隔）。 */
    private fun findCode(text: String): String? {
        // 连续 6 位数字；前后不能是数字/小数点/冒号/连字符，
        // 避免把 IP（192.168.0.100）、时间、端口误判为配对码（曾导致 Wrong password）
        Regex("(?<![\\d.:\\-])\\d{6}(?![\\d.:\\-])").find(text)?.let { return it.value }
        // 分散识别（如 1 1 4 5 1 4）拼接
        Regex("\\d(?:\\s+\\d){5}").find(text)?.let { m ->
            return m.value.filter { it.isDigit() }
        }
        // 分组识别（如 114 514）
        Regex("(?<![\\d.])\\d{3}\\s+\\d{3}(?![\\d.])").find(text)?.let { m ->
            return m.value.filter { it.isDigit() }
        }
        return null
    }
}
