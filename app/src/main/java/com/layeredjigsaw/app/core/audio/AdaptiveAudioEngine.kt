package com.layeredjigsaw.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.layeredjigsaw.app.R
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SoundEffect {
    GRAB,
    DROP,
    SNAP,
    UI,
    BELL,
    VICTORY
}

class AdaptiveAudioEngine(
    private val appContext: Context,
    pitchSeed: Long = DEFAULT_PITCH_SEED
) {
    private val pitchRandom = Random(pitchSeed)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_SFX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val sfxIds: Map<SoundEffect, Int> = mapOf(
        SoundEffect.GRAB to soundPool.load(appContext, R.raw.sfx_grab, 1),
        SoundEffect.DROP to soundPool.load(appContext, R.raw.sfx_drop, 1),
        SoundEffect.SNAP to soundPool.load(appContext, R.raw.sfx_snap, 1),
        SoundEffect.UI to soundPool.load(appContext, R.raw.sfx_ui, 1),
        SoundEffect.BELL to soundPool.load(appContext, R.raw.sfx_bell, 1),
        SoundEffect.VICTORY to soundPool.load(appContext, R.raw.sfx_victory, 1)
    )

    private val musicPlayers = mutableListOf<MediaPlayer>()
    private val currentVolumes = floatArrayOf(0f, 0f, 0f)
    private var fadeJob: Job? = null
    private var isMusicRunning = false
    private var muted = false
    private var lastActiveLayerIndex = 0

    fun isMuted(): Boolean = muted

    fun setMuted(isMuted: Boolean) {
        if (muted == isMuted) return
        muted = isMuted
        if (!isMusicRunning) return
        val targets = if (muted) {
            FloatArray(LAYER_VOLUMES.size) { 0f }
        } else {
            FloatArray(LAYER_VOLUMES.size) { idx ->
                if (idx <= lastActiveLayerIndex) LAYER_VOLUMES[idx] else 0f
            }
        }
        crossfadeTo(targets)
    }

    fun playSfx(effect: SoundEffect, varyPitch: Boolean = true) {
        if (muted) return
        val sampleId = sfxIds[effect] ?: return
        val pitch = if (varyPitch) {
            MIN_PITCH + pitchRandom.nextFloat() * (MAX_PITCH - MIN_PITCH)
        } else {
            1f
        }
        soundPool.play(sampleId, SFX_VOLUME, SFX_VOLUME, 1, 0, pitch)
    }

    fun startAdaptiveMusic(initialActiveLayerIndex: Int = 0) {
        lastActiveLayerIndex = initialActiveLayerIndex
        if (isMusicRunning) {
            setActiveMusicLayer(initialActiveLayerIndex)
            return
        }
        stopAndReleaseMusicPlayers()
        val rawTracks = listOf(R.raw.music_layer_1, R.raw.music_layer_2, R.raw.music_layer_3)
        rawTracks.forEachIndexed { index, rawRes ->
            val player = runCatching { MediaPlayer.create(appContext, rawRes) }.getOrNull() ?: return@forEachIndexed
            player.isLooping = true
            val initialVol = if (!muted && index <= initialActiveLayerIndex) LAYER_VOLUMES[index] else 0f
            player.setVolume(initialVol, initialVol)
            currentVolumes[index] = initialVol
            musicPlayers.add(player)
        }
        musicPlayers.forEach { runCatching { it.start() } }
        isMusicRunning = musicPlayers.isNotEmpty()
    }

    fun setActiveMusicLayer(activeLayerIndex: Int) {
        lastActiveLayerIndex = activeLayerIndex
        if (!isMusicRunning) return
        val targets = if (muted) {
            FloatArray(LAYER_VOLUMES.size) { 0f }
        } else {
            FloatArray(LAYER_VOLUMES.size) { idx ->
                if (idx <= activeLayerIndex) LAYER_VOLUMES[idx] else 0f
            }
        }
        crossfadeTo(targets)
    }

    fun pauseMusic() {
        musicPlayers.forEach { player ->
            runCatching { if (player.isPlaying) player.pause() }
        }
    }

    fun resumeMusic() {
        if (!isMusicRunning) return
        musicPlayers.forEach { player ->
            runCatching { if (!player.isPlaying) player.start() }
        }
    }

    fun stopMusic() {
        fadeJob?.cancel()
        stopAndReleaseMusicPlayers()
        isMusicRunning = false
    }

    fun release() {
        stopMusic()
        soundPool.release()
        scope.cancel()
    }

    private fun crossfadeTo(targetVolumes: FloatArray) {
        fadeJob?.cancel()
        val startVolumes = currentVolumes.copyOf()
        fadeJob = scope.launch {
            for (step in 1..FADE_STEPS) {
                val fraction = step.toFloat() / FADE_STEPS.toFloat()
                musicPlayers.forEachIndexed { index, player ->
                    val vol = startVolumes[index] + (targetVolumes[index] - startVolumes[index]) * fraction
                    currentVolumes[index] = vol
                    runCatching { player.setVolume(vol, vol) }
                }
                delay(FADE_STEP_DELAY_MS)
            }
        }
    }

    private fun stopAndReleaseMusicPlayers() {
        musicPlayers.forEach { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        musicPlayers.clear()
        currentVolumes.fill(0f)
    }

    companion object {
        private const val DEFAULT_PITCH_SEED = 42_019L
        private const val MAX_SFX_STREAMS = 6
        private const val SFX_VOLUME = 0.85f
        private const val MIN_PITCH = 0.94f
        private const val MAX_PITCH = 1.06f
        private const val FADE_STEPS = 16
        private const val FADE_STEP_DELAY_MS = 45L
        private val LAYER_VOLUMES = floatArrayOf(0.55f, 0.45f, 0.50f)
    }
}
