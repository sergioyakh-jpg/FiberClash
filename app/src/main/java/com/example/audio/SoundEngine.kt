package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundId {
    UI_CLICK,
    CARD_SELECT,
    CARD_DEPLOY,
    BRUCE_BARK,
    WELDER_ARC,
    BOSCH_IMPACT,
    OTDR_BEEP,
    CANNON_SHOT,
    SPELL_FREEZE,
    SPELL_RAGE,
    SPELL_LIGHTNING,
    SPELL_ARROWS,
    SPELL_TORNADO,
    SPELL_LOG,
    SPELL_ROCKET,
    SPELL_HEAL,
    OVERTIME_HORN,
    CHAOS_PICK,
    TOWER_DESTROY,
    CHEST_OPEN,
    VICTORY,
    DEFEAT,
    EXPLOSION_BLAST,
    HERO_UNLOCK,
    SAMURAI_GONG,
    PHANTOM_FART,
    PHANTOM_SHOT
}

enum class MusicTrack { NONE, INTRO, BATTLE, JAPANESE }

/**
 * Procedural PCM sound & music synthesizer built on Android AudioTrack.
 * Includes rich battle/spell SFX buffers, Intro electronic theme, and dynamic Clash-style Battle March music.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val buffers = HashMap<SoundId, ShortArray>()

    @Volatile
    private var introMusicPcm: ShortArray? = null

    @Volatile
    private var battleNormalPcm: ShortArray? = null

    @Volatile
    private var battleOverdrivePcm: ShortArray? = null

    @Volatile
    private var japaneseBattlePcm: ShortArray? = null

    @Volatile
    private var currentBattleOverdrive: Boolean = false

    @Volatile
    private var desiredMusicTrack: MusicTrack = MusicTrack.NONE

    private var musicJob: Job? = null
    private var battleMusicJob: Job? = null

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                musicJob?.cancel()
                musicJob = null
                battleMusicJob?.cancel()
                battleMusicJob = null
            } else {
                resumeDesiredMusicIfNeeded()
            }
        }

    @Volatile
    var musicVolume: Float = 0.85f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            field = clamped
            if (clamped <= 0.01f) {
                musicJob?.cancel()
                musicJob = null
                battleMusicJob?.cancel()
                battleMusicJob = null
            } else if (enabled) {
                resumeDesiredMusicIfNeeded()
            }
        }

    @Volatile
    var sfxVolume: Float = 1.0f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    init {
        scope.launch {
            pregenerateBuffers()
        }
    }

    private fun pregenerateBuffers() {
        buffers[SoundId.UI_CLICK] = synthUiClick()
        buffers[SoundId.CARD_SELECT] = synthCardSelect()
        buffers[SoundId.CARD_DEPLOY] = synthCardDeploy()
        buffers[SoundId.BRUCE_BARK] = synthBruceDoubleBark()
        buffers[SoundId.WELDER_ARC] = synthWelderArc()
        buffers[SoundId.BOSCH_IMPACT] = synthBoschImpact()
        buffers[SoundId.OTDR_BEEP] = synthOtdrBeep()
        buffers[SoundId.CANNON_SHOT] = synthCannonShot()
        buffers[SoundId.SPELL_FREEZE] = synthSpellFreeze()
        buffers[SoundId.SPELL_RAGE] = synthSpellRage()
        buffers[SoundId.SPELL_LIGHTNING] = synthSpellLightning()
        buffers[SoundId.SPELL_ARROWS] = synthSpellArrows()
        buffers[SoundId.SPELL_TORNADO] = synthSpellTornado()
        buffers[SoundId.SPELL_LOG] = synthSpellLog()
        buffers[SoundId.SPELL_ROCKET] = synthSpellRocket()
        buffers[SoundId.SPELL_HEAL] = synthSpellHeal()
        buffers[SoundId.OVERTIME_HORN] = synthOvertimeHorn()
        buffers[SoundId.CHAOS_PICK] = synthChaosPick()
        buffers[SoundId.TOWER_DESTROY] = synthTowerDestroy()
        buffers[SoundId.CHEST_OPEN] = synthChestOpen()
        buffers[SoundId.VICTORY] = synthVictoryFanfare()
        buffers[SoundId.DEFEAT] = synthDefeatTone()
        buffers[SoundId.EXPLOSION_BLAST] = synthExplosionBlast()
        buffers[SoundId.HERO_UNLOCK] = synthHeroUnlock()
        buffers[SoundId.SAMURAI_GONG] = synthSamuraiGong()
        buffers[SoundId.PHANTOM_FART] = synthPhantomFart()
        buffers[SoundId.PHANTOM_SHOT] = synthPhantomShot()
        introMusicPcm = synthIntroThemeTrack()
        battleNormalPcm = synthBattleThemeTrack(overdrive = false)
        battleOverdrivePcm = synthBattleThemeTrack(overdrive = true)
        japaneseBattlePcm = synthJapaneseBattleTrack()
    }

    private fun resumeDesiredMusicIfNeeded() {
        when (desiredMusicTrack) {
            MusicTrack.INTRO -> if (musicJob?.isActive != true) startIntroMusic()
            MusicTrack.BATTLE -> if (battleMusicJob?.isActive != true) startBattleMusic(currentBattleOverdrive, isJapanese = false)
            MusicTrack.JAPANESE -> if (battleMusicJob?.isActive != true) startBattleMusic(currentBattleOverdrive, isJapanese = true)
            MusicTrack.NONE -> Unit
        }
    }

    fun play(id: SoundId) {
        if (!enabled || sfxVolume <= 0.01f) return
        val pcm = buffers[id] ?: return
        scope.launch {
            playOneShotPcm(pcm)
        }
    }

    fun startIntroMusic() {
        desiredMusicTrack = MusicTrack.INTRO
        if (!enabled || musicVolume <= 0.01f) return
        battleMusicJob?.cancel()
        battleMusicJob = null
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val pcm = introMusicPcm ?: synthIntroThemeTrack().also { introMusicPcm = it }
            streamLoopingPcm(
                getPcm = { pcm },
                loopStartSample = 0
            )
        }
    }

    fun stopIntroMusic() {
        if (desiredMusicTrack == MusicTrack.INTRO) desiredMusicTrack = MusicTrack.NONE
        musicJob?.cancel()
        musicJob = null
    }

    fun startBattleMusic(overdrive: Boolean = false, isJapanese: Boolean = false) {
        desiredMusicTrack = if (isJapanese) MusicTrack.JAPANESE else MusicTrack.BATTLE
        currentBattleOverdrive = overdrive
        if (!enabled || musicVolume <= 0.01f) return
        musicJob?.cancel()
        musicJob = null
        if (battleMusicJob?.isActive == true) return
        battleMusicJob = scope.launch {
            if (isJapanese) {
                val jp = japaneseBattlePcm ?: synthJapaneseBattleTrack().also { japaneseBattlePcm = it }
                streamLoopingPcm(
                    getPcm = { jp },
                    loopStartSample = 0
                )
            } else {
                val normal = battleNormalPcm ?: synthBattleThemeTrack(false).also { battleNormalPcm = it }
                val fast = battleOverdrivePcm ?: synthBattleThemeTrack(true).also { battleOverdrivePcm = it }
                streamLoopingPcm(
                    getPcm = { if (currentBattleOverdrive) fast else normal },
                    loopStartSample = 0
                )
            }
        }
    }

    fun setBattleOverdrive(overdrive: Boolean) {
        currentBattleOverdrive = overdrive
    }

    fun stopBattleMusic() {
        if (desiredMusicTrack == MusicTrack.BATTLE || desiredMusicTrack == MusicTrack.JAPANESE) {
            desiredMusicTrack = MusicTrack.NONE
        }
        battleMusicJob?.cancel()
        battleMusicJob = null
    }

    private fun kotlinx.coroutines.CoroutineScope.streamLoopingPcm(
        getPcm: () -> ShortArray,
        loopStartSample: Int
    ) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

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
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.setVolume(if (enabled) musicVolume else 0f)
            track.play()
            val chunkSize = 2048
            var offset = 0
            try {
                while (isActive && enabled && musicVolume > 0.01f) {
                    track.setVolume(musicVolume)
                    val pcm = getPcm()
                    if (offset >= pcm.size) {
                        offset = loopStartSample.coerceIn(0, pcm.size - 1)
                    }
                    val remaining = pcm.size - offset
                    val count = minOf(chunkSize, remaining)
                    val written = track.write(pcm, offset, count)
                    if (written <= 0) break
                    offset += written
                    if (offset >= pcm.size) {
                        offset = loopStartSample.coerceIn(0, pcm.size - 1)
                    }
                }
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun playOneShotPcm(pcm: ShortArray) {
        runCatching {
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setVolume(if (enabled) sfxVolume else 0f)
            track.play()
            val durationMs = (pcm.size * 1000L) / sampleRate + 60L
            Thread.sleep(durationMs)
            track.stop()
            track.release()
        }
    }

    /**
     * Synthesizes a 12.8s melodic electronic intro + groove track.
     */
    private fun synthIntroThemeTrack(): ShortArray = synthFiberStorm(118f, false)
    private fun synthBattleThemeTrack(overdrive: Boolean): ShortArray = synthFiberStorm(if (overdrive) 168f else 140f, true)

    // Original "Fiber Storm": cinematic minor-key hybrid electronic battle theme.
    // 8 bars, deterministic instrumentation, beat-aligned loop with soft boundaries.
    private fun synthFiberStorm(bpm: Float, battle: Boolean): ShortArray {
        val step = 60.0 / bpm / 2.0
        val length = (64 * step * sampleRate).toInt()
        val random = Random(774)
        val roots = intArrayOf(50, 46, 53, 48, 50, 46, 55, 45)
        val melody = intArrayOf(74, 77, 81, 79, 77, 74, 72, 69, 70, 74, 77, 79, 77, 74, 72, 70,
            77, 81, 84, 81, 79, 77, 74, 72, 72, 76, 79, 81, 79, 76, 74, 69,
            74, 77, 81, 84, 81, 79, 77, 74, 70, 74, 77, 82, 81, 77, 74, 70,
            79, 82, 86, 82, 81, 79, 77, 74, 69, 73, 76, 81, 79, 76, 73, 74)
        fun hz(midi: Int) = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
        val fundamentals = roots.map { hz(it) }
        val third = roots.mapIndexed { i, note -> hz(note + if (i == 1 || i == 2 || i == 3 || i == 5 || i == 7) 4 else 3) }
        val fifth = roots.map { hz(it + 7) }
        val lead = melody.map { hz(it) }
        val tau = 2.0 * PI
        return ShortArray(length) { i ->
            val t = i.toDouble() / sampleRate
            val n = (t / step).toInt().coerceIn(0, 63)
            val u = t - n * step
            val bar = n / 8
            val beat = n % 8
            val root = fundamentals[bar]
            val env = (1.0 - exp(-u * 95)) * exp(-u * 5.2)
            val noise = random.nextDouble() * 2 - 1
            val barTime = (n % 8) * step + u
            val padEnv = minOf(1.0, barTime * 10, (8 * step - barTime) * 10).coerceAtLeast(0.0)
            var mix = (sin(tau * root * t) + 0.6 * sin(tau * third[bar] * t) + 0.65 * sin(tau * fifth[bar] * t)) * 0.09 * padEnv
            val bass = root / 2
            mix += (sin(tau * bass * u) + 0.45 * sin(tau * bass * 2 * u) + 0.15 * sin(tau * bass * 3 * u)) * env * 0.23
            val freq = lead[n]
            val vibrato = 0.035 * sin(tau * 5.0 * u)
            val brass = sin(tau * freq * u + vibrato) + 0.38 * sin(tau * freq * 2 * u) + 0.17 * sin(tau * freq * 3 * u)
            mix += brass * env * (if (battle) 0.15 else 0.19)
            val pluck = if (beat % 2 == 0) fifth[bar] * 2 else third[bar] * 2
            mix += sin(tau * pluck * u) * exp(-u * 15) * 0.07 * (1-exp(-u*160))
            if (beat % 2 == 0) {
                val kick = sin(tau * (48 * u + 125 * (1 - exp(-u * 30)) / 30))
                mix += kick * exp(-u * 17) * (if (battle) 0.46 else 0.33)
            }
            if (beat == 2 || beat == 6) mix += (noise * 0.7 + sin(tau * 180 * u) * 0.3) * exp(-u * 30) * 0.22
            if (beat % 2 == 1) mix += noise * exp(-u * 70) * 0.09
            if (battle && (beat == 0 || beat == 5)) mix += sin(tau * (82 * u + 32 * (1-exp(-u*12))/12)) * exp(-u*8) * 0.14
            val fade = minOf(1.0, t * 80, (length-i).toDouble() / (sampleRate * 0.016)).coerceAtLeast(0.0)
            val saturated = mix / (1 + kotlin.math.abs(mix) * 0.55)
            (saturated * fade * 32767).toInt().coerceIn(-32767,32767).toShort()
        }
    }

    private fun synthPhantomFart(): ShortArray = ShortArray((sampleRate*0.52f).toInt()) { i ->
        val t=i.toDouble()/sampleRate
        val phase=2*PI*(95*t+15*(1-exp(-t*15)))
        val buzz=sin(phase)+0.4*sin(phase*2)+0.25*sin(phase*3)
        (buzz * exp(-t*5) * (0.65+0.35*sin(t*100)) * 10000).toInt().toShort()
    }

    private fun synthPhantomShot(): ShortArray = ShortArray((sampleRate*0.24f).toInt()) { i ->
        val t=i.toDouble()/sampleRate
        val p=2*PI*(700*t+100*(1-exp(-t*20)))
        ((sin(p)+0.3*sin(p*2))*exp(-t*17)*18000).toInt().toShort()
    }

    private fun synthUiClick(): ShortArray {
        val len = (sampleRate * 0.045f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 960f - 420f * (i.toFloat() / len)
            val env = exp(-t * 85f)
            val s = sin(2.0 * PI * freq * t).toFloat() * env * 0.55f
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCardSelect(): ShortArray {
        val len = (sampleRate * 0.065f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val freq = 620f + 540f * (i.toFloat() / len)
            val env = exp(-t * 50f)
            val s = sin(2.0 * PI * freq * t).toFloat() * env * 0.5f
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCardDeploy(): ShortArray {
        val len = (sampleRate * 0.14f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val thump = sin(2.0 * PI * (180f - 95f * (t / 0.14f)) * t).toFloat() * exp(-t * 24f) * 0.55f
            val chime = sin(2.0 * PI * 680.0 * t).toFloat() * exp(-t * 32f) * 0.25f
            ((thump + chime) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCannonShot(): ShortArray {
        val len = (sampleRate * 0.12f).toInt()
        val rng = Random(303)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val pop = sin(2.0 * PI * (310f * exp(-t * 25f) + 70f) * t).toFloat() * exp(-t * 26f) * 0.48f
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 55f) * 0.22f
            ((pop + crack) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSpellFreeze(): ShortArray {
        val len = (sampleRate * 0.42f).toInt()
        val rng = Random(701)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val shimmer = (sin(2.0 * PI * 1480.0 * t) + sin(2.0 * PI * 2217.0 * t) * 0.6).toFloat() * exp(-t * 6.5f) * 0.28f
            val crackle = (rng.nextFloat() * 2f - 1f) * exp(-t * 9f) * 0.32f
            ((shimmer + crackle) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSpellRage(): ShortArray {
        val len = (sampleRate * 0.36f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val f = 320f + 780f * (t / 0.36f)
            val env = sin((t / 0.36f) * PI).toFloat()
            val s = (sin(2.0 * PI * f * t) + 0.4 * sin(2.0 * PI * f * 1.5 * t)).toFloat() * env * 0.42f
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSpellLightning(): ShortArray {
        val len = (sampleRate * 0.45f).toInt()
        val rng = Random(888)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            var zap = 0f
            for (bolt in 0..2) {
                val bt = t - bolt * 0.11f
                if (bt in 0f..0.10f) {
                    val env = exp(-bt * 24f)
                    zap += (sin(2.0 * PI * 980.0 * bt).toFloat() * 0.4f + (rng.nextFloat() * 2f - 1f) * 0.65f) * env
                }
            }
            val thunder = sin(2.0 * PI * (82f - 30f * (t / 0.45f)) * t).toFloat() * exp(-t * 5f) * 0.45f
            ((zap * 0.55f + thunder).coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSpellArrows(): ShortArray {
        val len = (sampleRate * 0.32f).toInt()
        val rng = Random(123)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val whoosh = (rng.nextFloat() * 2f - 1f) * sin((t / 0.32f) * PI).toFloat() * 0.42f
            val ping = sin(2.0 * PI * 1350.0 * t).toFloat() * exp(-t * 16f) * 0.25f
            ((whoosh + ping) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSpellTornado(): ShortArray {
        val len = (sampleRate * 0.50f).toInt()
        val rng = Random(666)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val swirl = 0.5f + 0.5f * sin(2.0 * PI * 8.0 * t).toFloat()
            val wind = (rng.nextFloat() * 2f - 1f) * swirl * sin((t / 0.50f) * PI).toFloat() * 0.48f
            val hum = sin(2.0 * PI * (160f + 90f * swirl) * t).toFloat() * 0.22f
            ((wind + hum) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthSpellLog(): ShortArray {
        val len = (sampleRate * 0.42f).toInt()
        val rng = Random(242)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val rumble = sin(2.0 * PI * 88.0 * t).toFloat() * 0.48f + (rng.nextFloat() * 2f - 1f) * 0.30f
            val env = sin((t / 0.42f) * PI).toFloat()
            ((rumble * env).coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSpellRocket(): ShortArray {
        val len = (sampleRate * 0.52f).toInt()
        val rng = Random(919)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val whoosh = if (t < 0.24f) {
                (rng.nextFloat() * 2f - 1f) * 0.35f + sin(2.0 * PI * (380f + 540f * t) * t).toFloat() * 0.32f
            } else {
                val bt = t - 0.24f
                (rng.nextFloat() * 2f - 1f) * exp(-bt * 8f) * 0.6f +
                    sin(2.0 * PI * (95f * exp(-bt * 6f) + 34f) * bt).toFloat() * exp(-bt * 5f) * 0.72f
            }
            (whoosh.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSpellHeal(): ShortArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 987.77f, 1046.5f)
        return synthArpeggio(notes, 0.07f, 0.50f)
    }

    private fun synthOvertimeHorn(): ShortArray {
        val len = (sampleRate * 0.55f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val env = sin((t / 0.55f) * PI).toFloat().coerceAtLeast(0.15f) * exp(-t * 1.8f)
            val horn = (sin(2.0 * PI * 220.0 * t) * 0.55 +
                sin(2.0 * PI * 329.63 * t) * 0.45 +
                sin(2.0 * PI * 440.0 * t) * 0.35).toFloat()
            ((horn * env).coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthChaosPick(): ShortArray {
        val notes = floatArrayOf(392.0f, 523.25f, 622.25f, 783.99f, 1046.5f)
        return synthArpeggio(notes, 0.065f, 0.55f)
    }

    private fun synthBruceDoubleBark(): ShortArray {
        val totalLen = (sampleRate * 0.28f).toInt()
        val barkDur = 0.085f
        val secondStart = 0.14f
        val rng = Random(42)
        return ShortArray(totalLen) { i ->
            val t = i.toFloat() / sampleRate
            var sample = 0f
            fun addBark(localT: Float, pitchBase: Float) {
                if (localT in 0f..barkDur) {
                    val norm = localT / barkDur
                    val f = pitchBase + 290f * sin(norm * PI).toFloat() - 180f * norm
                    val env = sin(norm * PI).toFloat() * exp(-norm * 1.4f)
                    val tone = sin(2.0 * PI * f * localT).toFloat() * 0.6f +
                        sin(2.0 * PI * f * 2.0f * localT).toFloat() * 0.25f +
                        (rng.nextFloat() * 2f - 1f) * 0.25f * (1f - norm)
                    sample += tone * env * 0.72f
                }
            }
            addBark(t, 440f)
            addBark(t - secondStart, 490f)
            (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthWelderArc(): ShortArray {
        val len = (sampleRate * 0.22f).toInt()
        val rng = Random(107)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val norm = i.toFloat() / len
            val env = sin(norm * PI).toFloat()
            val buzz = sin(2.0 * PI * 2150.0 * t).toFloat() * 0.35f +
                sin(2.0 * PI * 180.0 * t).toFloat() * 0.25f
            val crackle = if (rng.nextFloat() > 0.72f) (rng.nextFloat() * 2f - 1f) * 0.85f else (rng.nextFloat() * 2f - 1f) * 0.25f
            val s = (buzz + crackle) * env * 0.52f
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthBoschImpact(): ShortArray {
        val len = (sampleRate * 0.24f).toInt()
        val rng = Random(77)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            var sample = 0f
            for (p in 0..2) {
                val pt = t - p * 0.072f
                if (pt in 0f..0.065f) {
                    val norm = pt / 0.065f
                    val f = 135f - 85f * norm
                    val env = exp(-pt * 48f)
                    val thump = sin(2.0 * PI * f * pt).toFloat() * 0.85f +
                        (rng.nextFloat() * 2f - 1f) * 0.28f * exp(-pt * 80f)
                    sample += thump * env
                }
            }
            (sample * 0.75f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthOtdrBeep(): ShortArray {
        val len = (sampleRate * 0.32f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            var s = 0f
            if (t < 0.06f) {
                s = sin(2.0 * PI * 1920.0 * t).toFloat() * 0.48f
            } else if (t in 0.09f..0.15f) {
                s = sin(2.0 * PI * 2380.0 * t).toFloat() * 0.48f
            } else if (t > 0.16f) {
                val dt = t - 0.16f
                val f = 520f * exp(-dt * 12f) + 60f
                val env = exp(-dt * 16f)
                s = sin(2.0 * PI * f * dt).toFloat() * env * 0.7f
            }
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthExplosionBlast(): ShortArray {
        val len = (sampleRate * 0.34f).toInt()
        val rng = Random(515)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 9f) * 0.55f
            val sub = sin(2.0 * PI * (110f * exp(-t * 7f) + 38f) * t).toFloat() * exp(-t * 6.5f) * 0.65f
            ((noise + sub).coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthTowerDestroy(): ShortArray {
        val len = (sampleRate * 0.55f).toInt()
        val rng = Random(999)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val rumble = (rng.nextFloat() * 2f - 1f) * exp(-t * 5.5f) * 0.55f +
                sin(2.0 * PI * (95f - 55f * (t / 0.55f)) * t).toFloat() * exp(-t * 4f) * 0.55f
            val chime = if (t > 0.12f) {
                val ct = t - 0.12f
                (sin(2.0 * PI * 523.25 * ct) + sin(2.0 * PI * 659.25 * ct) + sin(2.0 * PI * 783.99 * ct)).toFloat() *
                    exp(-ct * 5f) * 0.18f
            } else 0f
            ((rumble + chime) * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthChestOpen(): ShortArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
        return synthArpeggio(notes, 0.11f, 0.55f)
    }

    private fun synthHeroUnlock(): ShortArray {
        val notes = floatArrayOf(440f, 554.37f, 659.25f, 880f, 1108.73f, 1318.51f)
        return synthArpeggio(notes, 0.09f, 0.85f)
    }

    private fun synthVictoryFanfare(): ShortArray {
        val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f)
        return synthArpeggio(notes, 0.13f, 0.75f)
    }

    private fun synthDefeatTone(): ShortArray {
        val notes = floatArrayOf(392.0f, 349.23f, 311.13f, 261.63f)
        return synthArpeggio(notes, 0.15f, 0.72f)
    }

    /**
     * Japanese Hirajoshi Pentatonic Koto + Taiko Drum + Shakuhachi Flute Battle Track for Sushi Mode.
     */
    private fun synthJapaneseBattleTrack(): ShortArray {
        val bpm = 128f
        val stepSec = 60f / bpm / 2f
        val stepsTotal = 32
        val totalSec = stepsTotal * stepSec
        val len = (sampleRate * totalSec).toInt()
        val rng = Random(777)

        // Hirajoshi scale: D4(293.66), Eb4(311.13), G4(392.00), A4(440.00), Bb4(466.16), D5(587.33), Eb5(622.25), G5(783.99)
        val kotoNotes = floatArrayOf(
            587.33f, 622.25f, 587.33f, 466.16f, 440.00f, 392.00f, 440.00f, 466.16f,
            587.33f, 783.99f, 622.25f, 587.33f, 466.16f, 440.00f, 311.13f, 293.66f,
            392.00f, 440.00f, 466.16f, 587.33f, 622.25f, 587.33f, 466.16f, 440.00f,
            392.00f, 311.13f, 293.66f, 311.13f, 392.00f, 440.00f, 587.33f, 440.00f
        )
        val shamisenBass = floatArrayOf(146.83f, 155.56f, 196.00f, 146.83f)

        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val stepIdx = (t / stepSec).toInt().coerceIn(0, stepsTotal - 1)
            val localT = t - stepIdx * stepSec
            val barIdx = (stepIdx / 8) % 4
            var mix = 0f

            // Taiko drum (deep resonant boom on 0, 3, 4, 6 + wooden hyoshigi clack on 2, 6)
            val b = stepIdx % 8
            if ((b == 0 || b == 3 || b == 4 || b == 6) && localT < 0.19f) {
                val tf = 48f + 108f * exp(-localT * 24f)
                mix += sin(2.0 * PI * tf * localT).toFloat() * exp(-localT * 12f) * 0.36f
            }
            if ((b == 2 || b == 6) && localT < 0.045f) {
                val clack = sin(2.0 * PI * 1420.0 * localT).toFloat() * 0.5f + (rng.nextFloat() * 2f - 1f) * 0.35f
                mix += clack * exp(-localT * 65f) * 0.18f
            }

            // Koto plucked pentatonic melody with crisp string harmonics
            val kf = kotoNotes[stepIdx]
            val kotoEnv = exp(-localT * 9.5f) * (1f - exp(-localT * 220f))
            val kotoWave = (sin(2.0 * PI * kf * t) * 0.65 +
                sin(2.0 * PI * kf * 2.0 * t) * 0.30 +
                sin(2.0 * PI * kf * 3.0 * t) * 0.14).toFloat()
            mix += kotoWave * kotoEnv * 0.24f

            // Shamisen / low drone bass
            val bf = shamisenBass[barIdx]
            val bEnv = exp(-localT * 6.0f)
            mix += sin(2.0 * PI * bf * t).toFloat() * bEnv * 0.18f

            // Shakuhachi bamboo flute sustained breathy overtone on bar starts
            val barT = t - barIdx * 8 * stepSec
            val fluteFreq = shamisenBass[barIdx] * 2f
            val fluteEnv = sin((barT / (8f * stepSec)).coerceIn(0f, 1f) * PI).toFloat() * 0.10f
            val breath = (rng.nextFloat() * 2f - 1f) * 0.18f
            mix += (sin(2.0 * PI * fluteFreq * t).toFloat() + breath) * fluteEnv

            val limited = mix.coerceIn(-0.90f, 0.90f)
            (limited * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthSamuraiGong(): ShortArray {
        val len = (sampleRate * 0.85f).toInt()
        val rng = Random(2025)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 3.2f) * (1f - exp(-t * 140f))
            val gong = (sin(2.0 * PI * 146.83 * t) * 0.55 +
                sin(2.0 * PI * 220.00 * t) * 0.35 +
                sin(2.0 * PI * 293.66 * t) * 0.28 +
                sin(2.0 * PI * 369.99 * t) * 0.16 +
                (rng.nextFloat() * 2f - 1f) * 0.14f * exp(-t * 18f)).toFloat()
            ((gong * env).coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun synthArpeggio(notes: FloatArray, stepSec: Float, totalSec: Float): ShortArray {
        val len = (sampleRate * totalSec).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sampleRate
            var s = 0f
            for (idx in notes.indices) {
                val nt = t - idx * stepSec
                if (nt >= 0f) {
                    val env = exp(-nt * 6.5f) * (1f - exp(-nt * 90f))
                    s += sin(2.0 * PI * notes[idx] * nt).toFloat() * env * 0.30f
                }
            }
            (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
