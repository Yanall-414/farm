package com.example.viewmodel

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.GameSettings
import com.example.domain.GraphicsQuality
import com.example.domain.GrassDensity
import com.example.domain.TargetFpsMode

internal object SettingsPrefsHelper {
    fun prefsFor(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences("terravale_settings", Context.MODE_PRIVATE)

    fun load(prefs: SharedPreferences): GameSettings {
        val quality = GraphicsQuality.fromRaw(prefs.getString("graphics", null))
        val defaults = quality.applyPreset(GameSettings(graphicsQuality = quality))
        return GameSettings(
            graphicsQuality = quality,
            targetFpsMode = TargetFpsMode.fromRaw(prefs.getString("fps", null)),
            cameraSensitivity = prefs.getFloat("cameraSensitivity", 1.0f).coerceIn(0.4f, 2.4f),
            masterVolume = prefs.getFloat("masterVol", 0.85f),
            sfxVolume = prefs.getFloat("sfxVol", 0.90f),
            musicVolume = prefs.getFloat("musicVol", 0.55f),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            rainShaderEnabled = prefs.getBoolean("rainShader", defaults.rainShaderEnabled),
            waterReflectionsEnabled = prefs.getBoolean("waterReflections", defaults.waterReflectionsEnabled),
            dynamicCloudsEnabled = prefs.getBoolean("dynamicClouds", defaults.dynamicCloudsEnabled),
            volumetricRaysEnabled = prefs.getBoolean("volumetricRays", defaults.volumetricRaysEnabled),
            grassDensity = GrassDensity.fromRaw(prefs.getString("grassDensity", defaults.grassDensity.name)),
            ssaoAndBloomEnabled = prefs.getBoolean("ssaoBloom", defaults.ssaoAndBloomEnabled),
        )
    }

    fun save(prefs: SharedPreferences, updated: GameSettings) {
        prefs.edit()
            .putString("graphics", updated.graphicsQuality.name)
            .putString("fps", updated.targetFpsMode.name)
            .putFloat("cameraSensitivity", updated.cameraSensitivity.coerceIn(0.4f, 2.4f))
            .putFloat("masterVol", updated.masterVolume)
            .putFloat("sfxVol", updated.sfxVolume)
            .putFloat("musicVol", updated.musicVolume)
            .putBoolean("haptics", updated.hapticsEnabled)
            .putBoolean("rainShader", updated.rainShaderEnabled)
            .putBoolean("waterReflections", updated.waterReflectionsEnabled)
            .putBoolean("dynamicClouds", updated.dynamicCloudsEnabled)
            .putBoolean("volumetricRays", updated.volumetricRaysEnabled)
            .putString("grassDensity", updated.grassDensity.name)
            .putBoolean("ssaoBloom", updated.ssaoAndBloomEnabled)
            .apply()
    }
}
