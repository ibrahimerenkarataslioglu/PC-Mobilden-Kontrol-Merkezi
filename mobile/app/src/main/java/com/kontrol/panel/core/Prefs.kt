package com.kontrol.panel.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/** Uygulama genelindeki küçük tercihler (tek kaynak). */
object Prefs {
    private var sp: SharedPreferences? = null

    val haptics = MutableStateFlow(true)
    val awake = MutableStateFlow(false)

    /** Tema modu: "system" (telefonun ayarını izle) | "light" | "dark". */
    val themeMode = MutableStateFlow("system")

    fun init(context: Context) {
        if (sp != null) return
        sp = context.applicationContext.getSharedPreferences("kpnl_ui", Context.MODE_PRIVATE)
        haptics.value = sp!!.getBoolean("haptics", true)
        awake.value = sp!!.getBoolean("awake", false)
        themeMode.value = sp!!.getString("themeMode", "system") ?: "system"
    }

    fun setHaptics(v: Boolean) {
        haptics.value = v
        sp?.edit()?.putBoolean("haptics", v)?.apply()
    }

    fun setAwake(v: Boolean) {
        awake.value = v
        sp?.edit()?.putBoolean("awake", v)?.apply()
    }

    fun setThemeMode(mode: String) {
        themeMode.value = mode
        sp?.edit()?.putString("themeMode", mode)?.apply()
    }
}
