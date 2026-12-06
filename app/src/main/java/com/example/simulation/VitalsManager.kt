package com.example.simulation

import com.example.domain.AudioCue
import com.example.domain.TimeState
import com.example.domain.ToolTier
import com.example.domain.VitalsState
import com.example.domain.WeatherType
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

        // 1. Ambient & Body Temperature Calculation
        val clockRad = ((time.minuteOfDay - 540f) / 1440f) * (Math.PI.toFloat() * 2f)
        var ambient = 20.5f + sin(clockRad) * 6.5f // ~14°C pre-dawn up to ~27°C afternoon
        if (time.weather == WeatherType.RAINY || time.weather == WeatherType.WINDY) {
            ambient -= 3.2f
        }
        var targetBodyTemp = ambient + 2.5f
        if (nearCampfire) targetBodyTemp += 14.0f
        if (lanternLit) targetBodyTemp += 3.0f
        if (isSprinting) targetBodyTemp += 1.5f
        // Clothing baseline keeps comfort in mild daytime, campfire helps at chilly nights
        val newBodyTemp = current.bodyTempC + (targetBodyTemp - current.bodyTempC) * (realDeltaSec * 0.25f).coerceIn(0f, 1f)

        // 2. Hunger (-2.5 / in-game hr baseline)
        val hungerDrainRate = 2.5f + (if (newBodyTemp < 15f) 0.6f else 0f) + (if (isSprinting) 0.4f else 0f)
        val wasHungerLow = current.isHungerLow
        val newHunger = (current.hunger - hungerDrainRate * inGameHours).coerceIn(0f, 100f)
        if (!wasHungerLow && newHunger < 25f && lowHungerCueCooldown <= 0f) {
            cues += AudioCue.STOMACH_GROWL
            lowHungerCueCooldown = 30f
            message = "Your stomach growls — eat soon!"
        }

        // 3. Thirst (-3.5 / in-game hr baseline) + Smart Auto-Sip (<20%)
        val thirstDrainRate = 3.5f + (if (ambient > 26f) 0.7f else 0f) + (if (isSprinting) 0.6f else 0f)
        var newThirst = (current.thirst - thirstDrainRate * inGameHours).coerceIn(0f, 100f)
        if (newThirst < 20f && tryConsumeAutoSip()) {
            newThirst = (newThirst + 35f).coerceAtMost(100f)
            cues += AudioCue.AUTO_SIP
            autoSipHappened = true
            message = "Auto-Sip from Water Canteen (+35% Hydration)"
        }

        // 4. Sickness timer & Stamina drain/regen
        val newSickness = (current.sicknessRemainingMinutes - inGameMinutes).coerceAtLeast(0f)
        var newStamina = current.stamina
        if (isSprinting) {
            val sprintDrainPerSec = if (isEncumbered) 3.6f else 1.8f
            newStamina = (newStamina - sprintDrainPerSec * realDeltaSec).coerceIn(0f, current.maxStamina)
        } else {
            val regen = current.passiveStaminaRegenPerInGameHour * inGameHours
            newStamina = (newStamina + regen).coerceIn(0f, current.maxStamina)
        }

        if (newStamina <= 15f && !current.isStaminaLow && lowStaminaCueCooldown <= 0f) {
            cues += AudioCue.LOW_STAMINA_BREATH
            lowStaminaCueCooldown = 25f
        }

        // 5. HP penalties every 10 in-game minutes when Hunger == 0, Thirst == 0, or extreme Temp
        var newHp = current.hp
        if (newHunger <= 0f) {
            tenMinHungerAccumulator += inGameMinutes
            if (tenMinHungerAccumulator >= 10f) {
                tenMinHungerAccumulator -= 10f
                newHp -= 2f
            }
        } else {
            tenMinHungerAccumulator = 0f
        }

        if (newThirst <= 0f) {
            tenMinThirstAccumulator += inGameMinutes
            if (tenMinThirstAccumulator >= 10f) {
                tenMinThirstAccumulator -= 10f
                newHp -= 3f
            }
        } else {
            tenMinThirstAccumulator = 0f
        }

        if (newBodyTemp < 15f || newBodyTemp > 40f) {
            tenMinTempAccumulator += inGameMinutes
            if (tenMinTempAccumulator >= 10f) {
                tenMinTempAccumulator -= 10f
                newHp -= 2.5f
            }
        } else {
            tenMinTempAccumulator = 0f
        }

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

    fun spendToolStamina(current: VitalsState, tier: ToolTier): Pair<VitalsState, Boolean> {
        val effMult = if (current.deepSleepBuff) 0.85f else 1.0f
        val cost = 4.0f * tier.staminaMultiplier * effMult
        val next = (current.stamina - cost).coerceAtLeast(0f)
        return current.copy(stamina = next) to (next <= 0f)
    }
}
