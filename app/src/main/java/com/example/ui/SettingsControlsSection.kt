package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.GameSettings
import com.example.domain.GraphicsQuality
import com.example.domain.GrassDensity
import com.example.domain.TargetFpsMode
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.OutlineEarth
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.WarmWoodCard

@Composable
internal fun SettingsControlsColumn(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_graphics), style = MaterialTheme.typography.titleMedium, color = HarvestGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChip(
                        selected = settings.graphicsQuality == q,
                        onClick = { onUpdateSettings { q.applyPreset(it) } },
                        label = { Text(q.displayName) },
                        modifier = Modifier.height(48.dp).testTag("quality_${q.name.lowercase()}"),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_fps), style = MaterialTheme.typography.titleMedium, color = HarvestGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetFpsMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.targetFpsMode == mode,
                        onClick = { onUpdateSettings { it.copy(targetFpsMode = mode) } },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.height(48.dp).testTag("fps_${mode.name.lowercase()}"),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.settings_grass_density), style = MaterialTheme.typography.titleMedium, color = HarvestGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GrassDensity.entries.forEach { density ->
                    FilterChip(
                        selected = settings.grassDensity == density,
                        onClick = { onUpdateSettings { it.copy(grassDensity = density) } },
                        label = { Text(density.displayName) },
                        modifier = Modifier.height(48.dp).testTag("grass_${density.name.lowercase()}"),
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_rain_shader),
                    checked = settings.rainShaderEnabled,
                    testTag = "toggle_rain_shader",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(rainShaderEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_water_reflections),
                    checked = settings.waterReflectionsEnabled,
                    testTag = "toggle_water_reflections",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(waterReflectionsEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_dynamic_clouds),
                    checked = settings.dynamicCloudsEnabled,
                    testTag = "toggle_dynamic_clouds",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(dynamicCloudsEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_volumetric_rays),
                    checked = settings.volumetricRaysEnabled,
                    testTag = "toggle_volumetric_rays",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(volumetricRaysEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_ssao_bloom),
                    checked = settings.ssaoAndBloomEnabled,
                    testTag = "toggle_ssao_bloom",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(ssaoAndBloomEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
                SettingsEffectSwitchCard(
                    label = stringResource(R.string.settings_haptics),
                    checked = settings.hapticsEnabled,
                    testTag = "toggle_haptics",
                    onCheckedChange = { on -> onUpdateSettings { it.copy(hapticsEnabled = on) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_camera_sensitivity),
                    style = MaterialTheme.typography.titleMedium,
                    color = HarvestGold,
                )
                Text(
                    text = "${(settings.cameraSensitivity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentLight,
                )
            }
            Slider(
                value = settings.cameraSensitivity.coerceIn(0.4f, 2.4f),
                onValueChange = { v -> onUpdateSettings { it.copy(cameraSensitivity = v.coerceIn(0.4f, 2.4f)) } },
                valueRange = 0.4f..2.4f,
                modifier = Modifier.testTag("slider_camera_sensitivity"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${stringResource(R.string.settings_audio_master)}: ${(settings.masterVolume * 100).toInt()}%", color = ParchmentLight)
                Slider(value = settings.masterVolume, onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } })
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("${stringResource(R.string.settings_audio_sfx)}: ${(settings.sfxVolume * 100).toInt()}%", color = ParchmentLight)
                Slider(value = settings.sfxVolume, onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } })
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("${stringResource(R.string.settings_audio_music)}: ${(settings.musicVolume * 100).toInt()}%", color = ParchmentLight)
                Slider(value = settings.musicVolume, onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } })
            }
        }
    }
}

@Composable
private fun SettingsEffectSwitchCard(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = WarmWoodCard,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .border(1.dp, OutlineEarth, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = ParchmentLight,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
