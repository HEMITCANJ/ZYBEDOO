package io.github.hemitcanj.zybedoo.data

import android.content.Context

class SettingsStore(context: Context) {

    private val prefs =
        context.getSharedPreferences("zbedoo_settings", Context.MODE_PRIVATE)

    var host: String
        get() = prefs.getString("host", "127.0.0.1") ?: "127.0.0.1"
        set(value) = prefs.edit().putString("host", value).apply()

    var pairPort: String
        get() = prefs.getString("pairPort", "") ?: ""
        set(value) = prefs.edit().putString("pairPort", value).apply()

    var pairCode: String
        get() = prefs.getString("pairCode", "") ?: ""
        set(value) = prefs.edit().putString("pairCode", value).apply()

    var connectPort: String
        get() = prefs.getString("connectPort", "5555") ?: "5555"
        set(value) = prefs.edit().putString("connectPort", value).apply()

    /** 界面风格："miuix"（HyperOS）/ "material"（Material You），默认 miuix。 */
    var uiMode: String
        get() = prefs.getString("uiMode", "miuix") ?: "miuix"
        set(value) = prefs.edit().putString("uiMode", value).apply()

    /** 假配对码弹窗校准记录的配对码坐标范围（屏幕像素），未校准为 null。 */
    var pairRegion: android.graphics.Rect?
        get() {
            val l = prefs.getFloat("pairRegionL", -1f)
            val t = prefs.getFloat("pairRegionT", -1f)
            val r = prefs.getFloat("pairRegionR", -1f)
            val b = prefs.getFloat("pairRegionB", -1f)
            return if (l >= 0 && t >= 0 && r > l && b > t) {
                android.graphics.Rect(l.toInt(), t.toInt(), r.toInt(), b.toInt())
            } else null
        }
        set(value) {
            val editor = prefs.edit()
            if (value == null) {
                editor.remove("pairRegionL").remove("pairRegionT")
                    .remove("pairRegionR").remove("pairRegionB")
            } else {
                editor.putFloat("pairRegionL", value.left.toFloat())
                    .putFloat("pairRegionT", value.top.toFloat())
                    .putFloat("pairRegionR", value.right.toFloat())
                    .putFloat("pairRegionB", value.bottom.toFloat())
            }
            editor.apply()
        }
}
