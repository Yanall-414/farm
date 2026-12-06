package com.example.simulation

import com.example.domain.Season
import com.example.domain.TimeState
import com.example.domain.WeatherType
import kotlin.random.Random

/**
 * Enforces Confirmed Decision 1:
 * Strictly 24 real minutes per 24 in-game hours (1.0 real sec = 1.0 in-game minute).
 * Implements 28-day Seasons (112 days/year) & weighted seasonal weather probabilities.
 */
class TimeManager {
    companion object {
        const val GAME_MINUTES_PER_REAL_SECOND = 1.0f
        const val WAKE_NORMAL_MINUTE = 360f       // 06:00 AM
        const val WAKE_PASSOUT_MINUTE = 480f      // 08:00 AM
        const val MIDNIGHT_MINUTE = 1440f         // 00:00 AM
        const val PASSOUT_MINUTE = 1560f          // 02:00 AM

        fun snowAmountFor(time: TimeState): Float = when {
            time.season != Season.WINTER -> 0f
            time.weather == WeatherType.BLIZZARD -> 1.0f
            time.weather == WeatherType.SNOW -> 0.92f
            else -> 0.78f
        }
    }

    data class SleepOutcome(
        val nextTime: TimeState,
        val staminaFraction: Float,
        val hpFraction: Float,
        val deepSleepBuff: Boolean,
        val goldPenalty: Int,
        val passedOut: Boolean,
    )

    fun advance(current: TimeState, realDeltaSec: Float, isPaused: Boolean): Pair<TimeState, Boolean> {
        if (isPaused || realDeltaSec <= 0f) return current to false
        val clampedDt = realDeltaSec.coerceAtMost(0.25f)
        val nextMin = current.minuteOfDay + clampedDt * GAME_MINUTES_PER_REAL_SECOND
        val shouldForcePassOut = nextMin >= PASSOUT_MINUTE
        return current.copy(minuteOfDay = nextMin) to shouldForcePassOut
    }

    fun resolveSleep(current: TimeState, currentGold: Int, forcePassOut: Boolean): SleepOutcome {
        val m = current.minuteOfDay
        var nextDay = current.day + 1
        var nextSeason = current.season
        var nextYear = current.year
        if (nextDay > 28) {
            nextDay = 1
            val seasonValues = Season.entries
            val nextIdx = (current.season.ordinal + 1) % seasonValues.size
            nextSeason = seasonValues[nextIdx]
            if (nextIdx == 0) nextYear += 1
        }
        val nextWeather = rollWeather(nextSeason, nextYear * 1000 + nextSeason.ordinal * 31 + nextDay)

        return when {
            forcePassOut || m >= PASSOUT_MINUTE -> {
                val penalty = ((currentGold * 0.10f).toInt()).coerceIn(0, 1000)
                SleepOutcome(
                    nextTime = TimeState(nextYear, nextSeason, nextDay, WAKE_PASSOUT_MINUTE, nextWeather),
                    staminaFraction = 0.50f,
                    hpFraction = 0.80f,
                    deepSleepBuff = false,
                    goldPenalty = penalty,
                    passedOut = true,
                )
            }
            m >= MIDNIGHT_MINUTE -> {
                SleepOutcome(
                    nextTime = TimeState(nextYear, nextSeason, nextDay, WAKE_NORMAL_MINUTE, nextWeather),
                    staminaFraction = 0.75f,
                    hpFraction = 1.0f,
                    deepSleepBuff = false,
                    goldPenalty = 0,
                    passedOut = false,
                )
            }
            else -> {
                SleepOutcome(
                    nextTime = TimeState(nextYear, nextSeason, nextDay, WAKE_NORMAL_MINUTE, nextWeather),
                    staminaFraction = 1.0f,
                    hpFraction = 1.0f,
                    deepSleepBuff = true,
                    goldPenalty = 0,
                    passedOut = false,
                )
            }
        }
    }

    private fun rollWeather(season: Season, seed: Int): WeatherType {
        val roll = Random(seed).nextInt(100)
        return when (season) {
            Season.SPRING -> when {
                roll < 60 -> WeatherType.SUNNY
                roll < 70 -> WeatherType.CLOUDY
                roll < 95 -> WeatherType.RAINY
                else -> WeatherType.WINDY
            }
            Season.SUMMER -> when {
                roll < 70 -> WeatherType.SUNNY
                roll < 85 -> WeatherType.THUNDERSTORM
                else -> WeatherType.HEATWAVE
            }
            Season.AUTUMN -> when {
                roll < 40 -> WeatherType.SUNNY
                roll < 80 -> WeatherType.WINDY
                else -> WeatherType.RAINY
            }
            Season.WINTER -> when {
                roll < 60 -> WeatherType.SNOW
                roll < 85 -> WeatherType.BLIZZARD
                else -> WeatherType.FREEZING_CLEAR
            }
        }
    }
}
