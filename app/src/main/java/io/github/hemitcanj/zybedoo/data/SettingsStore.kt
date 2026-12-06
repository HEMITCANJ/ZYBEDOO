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
}
