package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.ToolTier
import com.example.domain.VitalsState
import com.example.domain.WeatherType
import com.example.domain.ZoneId
import kotlin.math.sin

class VitalsManager {
    private var tenMinHungerAccumulator = 0f
    private var tenMinThirstAccumulator = 0f
    private var tenMinTempAccumulator = 0f
    private var lowHungerCueCooldown = 0f
    private var lowStaminaCueCooldown = 0f

    data class TickResult(
        val vitals: VitalsState,
        val triggeredCues: List<AudioCue> = emptyList(),
        val autoSipTriggered: Boolean = false,
        val collapseFromStamina: Boolean = false,
        val collapseFromHp: Boolean = false,
        val statusMessage: String? = null,
    )

    fun tick(
        current: VitalsState,
        time: TimeState,
        realDeltaSec: Float,
        isSprinting: Boolean,
        isEncumbered: Boolean,
        nearCampfire: Boolean,
        lanternLit: Boolean,
        zone: ZoneId = ZoneId.HOMESTEAD,
        cavernFloor: Int = 0,
        armorTier: Int = 0,
        inHotSprings: Boolean = false,
        hasInsulatedFlask: Boolean = false,
        tryConsumeAutoSip: () -> Boolean,
    ): TickResult {
        if (realDeltaSec <= 0f) return TickResult(current)
        val inGameMinutes = realDeltaSec * TimeManager.GAME_MINUTES_PER_REAL_SECOND
        val inGameHours = inGameMinutes / 60f

        lowHungerCueCooldown = (lowHungerCueCooldown - realDeltaSec).coerceAtLeast(0f)
        lowStaminaCueCooldown = (lowStaminaCueCooldown - realDeltaSec).coerceAtLeast(0f)

        val cues = mutableListOf<AudioCue>()
        var autoSipHappened = false
        var message: String? = null

        val clockRad = ((time.minuteOfDay - 540f) / 1440f) * (Math.PI.toFloat() * 2f)
        val seasonBase = when (time.season) {
            Season.SPRING -> 20.5f
            Season.SUMMER -> 27.5f
            Season.AUTUMN -> 15.5f
            Season.WINTER -> -1.5f
        }
        var ambient = if (zone == ZoneId.CAVERN) {
            when {
                cavernFloor >= 46 -> 41.5f // Volcanic Gold & Lava Depths
                cavernFloor in 16..30 -> 6.5f // Frozen Iron Caverns
                else -> 16.5f
            }
        } else {
            seasonBase + sin(clockRad) * 6.5f + zone.ambientTempOffsetC + when (time.weather) {
                WeatherType.RAINY, WeatherType.WINDY -> -3.2f
                WeatherType.THUNDERSTORM -> -4.5f
                WeatherType.HEATWAVE -> 7.5f
                WeatherType.SNOW, WeatherType.FREEZING_CLEAR -> -5.5f
                WeatherType.BLIZZARD -> -9.5f
                else -> 0f
            }
        }

        val armorColdProtection = when (armorTier) {
            1 -> 5.0f
            2 -> 3.0f
            3 -> 4.0f
            else -> 0f
        }
        var targetBodyTemp = ambient + 2.5f + (if (ambient < 15f) armorColdProtection else 0f)
        if (time.season == Season.WINTER && !nearCampfire && !lanternLit && zone != ZoneId.CAVERN) {
            targetBodyTemp -= 2.0f
        }
        if (nearCampfire) targetBodyTemp += 14.0f
        if (lanternLit) targetBodyTemp += 3.0f
        if (inHotSprings) targetBodyTemp = 34.0f
        if (isSprinting) targetBodyTemp += 1.5f
        if (hasInsulatedFlask && targetBodyTemp > 38f) targetBodyTemp -= 3.0f
        val newBodyTemp = current.bodyTempC + (targetBodyTemp - current.bodyTempC) * (realDeltaSec * 0.25f).coerceIn(0f, 1f)

        val hungerDrainRate = 2.5f + (if (newBodyTemp < 15f) 0.6f else 0f) + (if (isSprinting) 0.4f else 0f)
        val wasHungerLow = current.isHungerLow
        val newHunger = (current.hunger - hungerDrainRate * inGameHours).coerceIn(0f, 100f)
        if (!wasHungerLow && newHunger < 25f && lowHungerCueCooldown <= 0f) {
            cues += AudioCue.STOMACH_GROWL
            lowHungerCueCooldown = 30f
            message = "Your stomach growls — eat soon!"
        }

        val baseThirstDrain = 3.5f + (if (ambient > 26f) 0.7f else 0f) + (if (isSprinting) 0.6f else 0f)
        val weatherThirstMult = if (time.weather == WeatherType.HEATWAVE && zone != ZoneId.CAVERN) 2.0f else 1.0f
        val flaskMult = if (hasInsulatedFlask) 0.85f else 1.0f
        var newThirst = (current.thirst - baseThirstDrain * weatherThirstMult * flaskMult * inGameHours).coerceIn(0f, 100f)
        if (newThirst < 20f && tryConsumeAutoSip()) {
            newThirst = (newThirst + 35f).coerceAtMost(100f)
            cues += AudioCue.AUTO_SIP
            autoSipHappened = true
            message = "Auto-Sip triggered (+35% Hydration)"
        }

        val newSickness = (current.sicknessRemainingMinutes - inGameMinutes).coerceAtLeast(0f)
        var newStamina = current.stamina
        if (isSprinting) {
            val sprintDrainPerSec = if (isEncumbered) 3.6f else 1.8f
            newStamina = (newStamina - sprintDrainPerSec * realDeltaSec).coerceIn(0f, current.maxStamina)
        } else {
            val regen = current.passiveStaminaRegenPerInGameHour * inGameHours + (if (inHotSprings) 16f * realDeltaSec else 0f)
            newStamina = (newStamina + regen).coerceIn(0f, current.maxStamina)
        }

        if (newStamina <= 15f && !current.isStaminaLow && lowStaminaCueCooldown <= 0f) {
            cues += AudioCue.LOW_STAMINA_BREATH
            lowStaminaCueCooldown = 25f
        }

        var newHp = current.hp + (if (inHotSprings) 10f * realDeltaSec else 0f)
        if (newHunger <= 0f) {
            tenMinHungerAccumulator += inGameMinutes
            if (tenMinHungerAccumulator >= 10f) {
                tenMinHungerAccumulator -= 10f
                newHp -= 2f
            }
        } else tenMinHungerAccumulator = 0f

        if (newThirst <= 0f) {
            tenMinThirstAccumulator += inGameMinutes
            if (tenMinThirstAccumulator >= 10f) {
                tenMinThirstAccumulator -= 10f
                newHp -= 3f
            }
        } else tenMinThirstAccumulator = 0f

        if ((newBodyTemp < 15f || newBodyTemp > 40f) && !inHotSprings) {
            tenMinTempAccumulator += inGameMinutes
            if (tenMinTempAccumulator >= 10f) {
                tenMinTempAccumulator -= 10f
                newHp -= 2.5f
            }
        } else tenMinTempAccumulator = 0f

        newHp = newHp.coerceIn(0f, current.maxHp)
        val updated = current.copy(
            hp = newHp,
            stamina = newStamina,
            hunger = newHunger,
            thirst = newThirst,
            bodyTempC = newBodyTemp,
            ambientTempC = ambient,
            sicknessRemainingMinutes = newSickness,
        )
        return TickResult(
            vitals = updated,
            triggeredCues = cues,
            autoSipTriggered = autoSipHappened,
            collapseFromStamina = isSprinting && newStamina <= 0f,
            collapseFromHp = newHp <= 0f,
            statusMessage = message,
        )
    }

    fun spendToolStamina(current: VitalsState, tier: ToolTier, isMining: Boolean = false): Pair<VitalsState, Boolean> {
        val effMult = if (current.deepSleepBuff) 0.85f else 1.0f
        val mineMult = if (isMining && current.miningSpeedBuff) 0.85f else 1.0f
        val cost = 4.0f * tier.staminaMultiplier * effMult * mineMult
        val next = (current.stamina - cost).coerceAtLeast(0f)
        return current.copy(stamina = next) to (next <= 0f)
    }
}
