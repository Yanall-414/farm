package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.AudioCue
import com.example.domain.GameSettings
import com.example.domain.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.random.Random

class AdaptiveAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val soundPool: SoundPool
    private val soundIds = HashMap<AudioCue, Int>()
    private val vibrator: Vibrator?

    @Volatile private var settings = GameSettings()
    @Volatile private var tensionLevel = 0f
    @Volatile private var riverProximity = 0f
    @Volatile private var activeZone = ZoneId.HOMESTEAD
    @Volatile private var isPaused = false
    private var musicJob: Job? = null
    @Volatile private var activeTrack: AudioTrack? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        scope.launch { preloadAllCues() }
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
    }

    fun updateEnvironment(tension: Float, nearRiver: Float, zone: ZoneId = activeZone) {
        tensionLevel = tension.coerceIn(0f, 1f)
        riverProximity = nearRiver.coerceIn(0f, 1f)
        activeZone = zone
    }

    fun startAmbientMusic() {
        isPaused = false
        try { activeTrack?.play() } catch (_: Throwable) {}
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val sampleRate = 22050
            val bufSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(bufSamples * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            activeTrack = track

            val pcm = ShortArray(bufSamples)
            val scales: Map<ZoneId, FloatArray> = mapOf(
                ZoneId.HOMESTEAD to floatArrayOf(293.66f, 329.63f, 369.99f, 440.0f, 493.88f, 587.33f, 659.25f, 739.99f),
                ZoneId.WILLOW_TOWN to floatArrayOf(392.00f, 440.0f, 493.88f, 587.33f, 659.25f, 783.99f, 880.0f, 987.77f),
                ZoneId.MISTY_WOODS to floatArrayOf(293.66f, 329.63f, 349.23f, 440.0f, 493.88f, 523.25f, 587.33f, 659.25f),
                ZoneId.NORTHERN_PEAKS to floatArrayOf(220.0f, 261.63f, 293.66f, 329.63f, 392.0f, 440.0f, 523.25f, 659.25f),
                ZoneId.CAVERN to floatArrayOf(196.0f, 233.08f, 261.63f, 293.66f, 349.23f, 392.0f, 466.16f, 523.25f),
            )
            val melodyNotes = intArrayOf(0, 2, 3, 5, 4, 3, 2, 1, 0, 3, 4, 6, 5, 3, 2, 0)
            var tSec = 0.0
            val dt = 1.0 / sampleRate
            var lpRiver = 0.0

            try {
                track.play()
                while (isActive) {
                    if (isPaused) {
                        Thread.sleep(60)
                        continue
                    }
                    val vol = (settings.masterVolume * settings.musicVolume).coerceIn(0f, 1f)
                    val tension = tensionLevel
                    val river = riverProximity
                    val zone = activeZone
                    val scale = scales[zone] ?: scales.getValue(ZoneId.HOMESTEAD)
                    val notePeriod = when (zone) {
                        ZoneId.WILLOW_TOWN -> 0.85
                        ZoneId.CAVERN -> 1.45
                        ZoneId.NORTHERN_PEAKS -> 1.30
                        else -> 1.15
                    }
                    val droneHz = if (zone == ZoneId.CAVERN) 98.0 else if (zone == ZoneId.WILLOW_TOWN) 196.0 else 146.83

                    for (i in 0 until bufSamples) {
                        val noteSlot = ((tSec / notePeriod).toInt()) % melodyNotes.size
                        val noteLocalT = tSec % notePeriod
                        val freq = scale[melodyNotes[noteSlot]]
                        val env = exp(-noteLocalT * (if (zone == ZoneId.WILLOW_TOWN) 3.1 else 2.2)) * (1.0 - exp(-noteLocalT * 35.0))
                        val harm2 = if (zone == ZoneId.NORTHERN_PEAKS) 0.24 else 0.14
                        val lead = sin(2.0 * PI * freq * tSec) * 0.55 + sin(2.0 * PI * freq * 2.0 * tSec) * harm2
                        val drone = sin(2.0 * PI * droneHz * tSec) * (if (zone == ZoneId.CAVERN) 0.24 else 0.15)

                        val pulsePhase = (tSec * 1.6) % 1.0
                        val pulse = if (tension > 0.1f) {
                            sin(2.0 * PI * 68.0 * tSec) * exp(-pulsePhase * 11.0) * tension * 0.45
                        } else 0.0

                        val white = Random.nextDouble(-1.0, 1.0)
                        lpRiver = lpRiver * 0.92 + white * 0.08
                        val riverBed = lpRiver * river * 0.30

                        val sample = (lead * env * 0.35 + drone + pulse + riverBed) * vol
                        pcm[i] = (sample.coerceIn(-0.95, 0.95) * 28000).toInt().toShort()
                        tSec += dt
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
            } finally {
                activeTrack = null
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {}
            }
        }
    }

    fun pauseAudio() {
        isPaused = true
        try { activeTrack?.pause() } catch (_: Throwable) {}
    }

    fun resumeAudio() {
        isPaused = false
        startAmbientMusic()
    }

    fun playCue(
        cue: AudioCue,
        emitterX: Float = 0f,
        emitterZ: Float = 0f,
        listenerX: Float = 0f,
        listenerZ: Float = 0f,
        listenerYawDeg: Float = 0f,
        spatial: Boolean = false,
        withHaptic: Boolean = false,
    ) {
        val sid = soundIds[cue] ?: return
        val baseVol = (settings.masterVolume * settings.sfxVolume).coerceIn(0f, 1f)
        if (baseVol <= 0.01f) return

        var left = baseVol
        var right = baseVol
        if (spatial) {
            val dx = emitterX - listenerX
            val dz = emitterZ - listenerZ
            val dist = sqrt(dx * dx + dz * dz)
            val atten = (1f - dist / 24f).coerceIn(0.15f, 1f)
            val yawRad = Math.toRadians(listenerYawDeg.toDouble())
            val rightX = cos(yawRad).toFloat()
            val rightZ = -sin(yawRad).toFloat()
            val pan = if (dist > 0.05f) ((dx * rightX + dz * rightZ) / dist).coerceIn(-1f, 1f) else 0f
            left = baseVol * atten * ((1f - pan) * 0.5f + 0.35f).coerceIn(0f, 1f)
            right = baseVol * atten * ((1f + pan) * 0.5f + 0.35f).coerceIn(0f, 1f)
        }
        soundPool.play(sid, left, right, 1, 0, 1.0f)
        if (withHaptic) triggerHaptic(cue)
    }

    fun triggerHaptic(cue: AudioCue) {
        if (!settings.hapticsEnabled || vibrator == null || !vibrator.hasVibrator()) return
        val ms = when (cue) {
            AudioCue.PICK_ORE, AudioCue.AXE_WOOD, AudioCue.MONSTER_HIT, AudioCue.GEODE_CRACK -> 28L
            AudioCue.TENT_PITCH, AudioCue.CAMPFIRE_LIGHT, AudioCue.FESTIVAL, AudioCue.DOOR_BUILD -> 35L
            else -> 14L
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        } catch (_: Throwable) {}
    }

    private fun preloadAllCues() {
        val sampleRate = 22050
        val musicCues = setOf(
            AudioCue.MUSIC_FARM, AudioCue.MUSIC_TOWN, AudioCue.MUSIC_WOODS,
            AudioCue.MUSIC_PEAKS, AudioCue.MUSIC_CAVE, AudioCue.MUSIC_TENSION,
        )
        for (cue in AudioCue.entries) {
            if (cue in musicCues) continue
            val resId = appContext.resources.getIdentifier(cue.name.lowercase(), "raw", appContext.packageName)
            if (resId != 0) {
                soundIds[cue] = soundPool.load(appContext, resId, 1)
                continue
            }
            val pcm = synthesizeCuePcm(cue, sampleRate)
            val file = File(appContext.cacheDir, "synth_${cue.name.lowercase()}.wav")
            writeWav(file, pcm, sampleRate)
            soundIds[cue] = soundPool.load(file.absolutePath, 1)
        }
    }

    private fun synthesizeCuePcm(cue: AudioCue, sr: Int): ShortArray {
        val durationSec = when (cue) {
            AudioCue.STOMACH_GROWL -> 0.55f
            AudioCue.SLEEP_CHIME, AudioCue.TENT_PITCH, AudioCue.FESTIVAL -> 0.45f
            AudioCue.UI_TAP -> 0.08f
            else -> 0.24f
        }
        val n = (sr * durationSec).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val env = exp(-t * when (cue) {
                AudioCue.UI_TAP -> 40.0
                AudioCue.PICK_ORE, AudioCue.COIN_TRADE, AudioCue.GEODE_CRACK -> 14.0
                AudioCue.STOMACH_GROWL -> 4.5
                else -> 12.0
            })
            val noise = Random.nextDouble(-1.0, 1.0)
            lp = lp * 0.78 + noise * 0.22
            val s = when (cue) {
                AudioCue.AXE_WOOD -> sin(2 * PI * 145 * t * exp(-t * 4)) * 0.7 + lp * 0.45
                AudioCue.PICK_ORE -> sin(2 * PI * 1180 * t) * 0.55 + sin(2 * PI * 1790 * t) * 0.35 + noise * 0.2
                AudioCue.HOE_TILL -> lp * 0.75 + sin(2 * PI * 110 * t) * 0.35
                AudioCue.WATER_SPLASH, AudioCue.AUTO_SIP, AudioCue.FISH_SPLASH ->
                    (noise * 0.45 + sin(2 * PI * (420 + 260 * t) * t) * 0.45)
                AudioCue.STOMACH_GROWL -> sin(2 * PI * (72 + 18 * sin(2 * PI * 6 * t)) * t) * 0.75 + lp * 0.2
                AudioCue.LOW_STAMINA_BREATH -> lp * sin(PI * t / durationSec) * 0.65
                AudioCue.FOOTSTEP_GRASS -> lp * 0.55
                AudioCue.FOOTSTEP_STONE -> sin(2 * PI * 210 * t) * 0.45 + noise * 0.25
                AudioCue.COIN_TRADE -> sin(2 * PI * 1318.5 * t) * 0.5 + sin(2 * PI * 1760 * t) * 0.4
                AudioCue.TENT_PITCH, AudioCue.CAMPFIRE_LIGHT -> lp * 0.45 + sin(2 * PI * 320 * t) * 0.35
                AudioCue.SLEEP_CHIME -> sin(2 * PI * 523.25 * t) * 0.45 + sin(2 * PI * 659.25 * t) * 0.4
                AudioCue.MONSTER_HIT -> sin(2 * PI * 160 * t) * 0.6 + noise * 0.4
                AudioCue.GIFT -> sin(2 * PI * 587.33 * t) * 0.45 + sin(2 * PI * 880 * t) * 0.4
                AudioCue.GEODE_CRACK -> sin(2 * PI * 940 * t) * 0.5 + noise * 0.45
                AudioCue.FESTIVAL -> sin(2 * PI * 523.25 * t) * 0.35 + sin(2 * PI * 659.25 * t) * 0.35 + sin(2 * PI * 783.99 * t) * 0.3
                AudioCue.CHEST_OPEN -> lp * 0.5 + sin(2 * PI * 240 * t) * 0.4
                AudioCue.DOOR_BUILD -> sin(2 * PI * 180 * t) * 0.55 + sin(2 * PI * 420 * t) * 0.3
                AudioCue.UI_TAP -> sin(2 * PI * 680 * t) * 0.45
                else -> 0.0
            }
            out[i] = (s * env * 24000).coerceIn(-32767.0, 32767.0).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val totalSize = 36 + dataSize
        FileOutputStream(file).use { fos ->
            val hdr = ByteArray(44)
            hdr[0] = 'R'.code.toByte(); hdr[1] = 'I'.code.toByte(); hdr[2] = 'F'.code.toByte(); hdr[3] = 'F'.code.toByte()
            hdr[4] = (totalSize and 0xff).toByte(); hdr[5] = ((totalSize shr 8) and 0xff).toByte()
            hdr[6] = ((totalSize shr 16) and 0xff).toByte(); hdr[7] = ((totalSize shr 24) and 0xff).toByte()
            hdr[8] = 'W'.code.toByte(); hdr[9] = 'A'.code.toByte(); hdr[10] = 'V'.code.toByte(); hdr[11] = 'E'.code.toByte()
            hdr[12] = 'f'.code.toByte(); hdr[13] = 'm'.code.toByte(); hdr[14] = 't'.code.toByte(); hdr[15] = ' '.code.toByte()
            hdr[16] = 16; hdr[20] = 1; hdr[22] = 1
            hdr[24] = (sampleRate and 0xff).toByte(); hdr[25] = ((sampleRate shr 8) and 0xff).toByte()
            hdr[26] = ((sampleRate shr 16) and 0xff).toByte(); hdr[27] = ((sampleRate shr 24) and 0xff).toByte()
            val byteRate = sampleRate * 2
            hdr[28] = (byteRate and 0xff).toByte(); hdr[29] = ((byteRate shr 8) and 0xff).toByte()
            hdr[30] = ((byteRate shr 16) and 0xff).toByte(); hdr[31] = ((byteRate shr 24) and 0xff).toByte()
            hdr[32] = 2; hdr[34] = 16
            hdr[36] = 'd'.code.toByte(); hdr[37] = 'a'.code.toByte(); hdr[38] = 't'.code.toByte(); hdr[39] = 'a'.code.toByte()
            hdr[40] = (dataSize and 0xff).toByte(); hdr[41] = ((dataSize shr 8) and 0xff).toByte()
            hdr[42] = ((dataSize shr 16) and 0xff).toByte(); hdr[43] = ((dataSize shr 24) and 0xff).toByte()
            fos.write(hdr)
            val bytes = ByteArray(dataSize)
            for (i in pcm.indices) {
                val v = pcm[i].toInt()
                bytes[i * 2] = (v and 0xff).toByte()
                bytes[i * 2 + 1] = ((v shr 8) and 0xff).toByte()
            }
            fos.write(bytes)
        }
    }

    fun release() {
        musicJob?.cancel()
        scope.cancel()
        soundPool.release()
    }
}
