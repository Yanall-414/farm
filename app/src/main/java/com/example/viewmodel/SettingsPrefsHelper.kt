package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.GameSettings
import com.example.domain.GraphicsQuality
import com.example.domain.TargetFpsMode

internal object SettingsPrefsHelper {
    fun prefsFor(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences("terravale_settings", Context.MODE_PRIVATE)

    fun load(prefs: SharedPreferences): GameSettings = GameSettings(
        graphicsQuality = GraphicsQuality.fromRaw(prefs.getString("graphics", null)),
        targetFpsMode = TargetFpsMode.fromRaw(prefs.getString("fps", null)),
        masterVolume = prefs.getFloat("masterVol", 0.85f),
        sfxVolume = prefs.getFloat("sfxVol", 0.90f),
        musicVolume = prefs.getFloat("musicVol", 0.55f),
        hapticsEnabled = prefs.getBoolean("haptics", true),
    )

    fun save(prefs: SharedPreferences, updated: GameSettings) {
        prefs.edit()
            .putString("graphics", updated.graphicsQuality.name)
            .putString("fps", updated.targetFpsMode.name)
            .putFloat("masterVol", updated.masterVolume)
            .putFloat("sfxVol", updated.sfxVolume)
            .putFloat("musicVol", updated.musicVolume)
            .putBoolean("haptics", updated.hapticsEnabled)
            .apply()
    }
}
