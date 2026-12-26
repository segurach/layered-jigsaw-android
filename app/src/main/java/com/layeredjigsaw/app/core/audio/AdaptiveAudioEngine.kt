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

enum class MusicTrack {
    MENU,
    JAPAN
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

    private var musicPlayer: MediaPlayer? = null
    private var activeTrack: MusicTrack? = null
    private var currentVolume = 0f
    private var fadeJob: Job? = null
    private var isPausedByLifecycle = false
    private var muted = false
    private var lastActiveLayerIndex = 0
    private var isMuseumDucking = false

    fun isMuted(): Boolean = muted

    /** Mutes or unmutes background music only, preserving tactile puzzle SFX. */
    fun setMuted(isMuted: Boolean) {
        if (muted == isMuted) return
        muted = isMuted
        val target = if (muted) 0f else targetVolumeFor(activeTrack, lastActiveLayerIndex, isMuseumDucking)
        fadeVolumeTo(target)
    }

    fun playSfx(effect: SoundEffect, varyPitch: Boolean = true) {
        val sampleId = sfxIds[effect] ?: return
        val pitch = if (varyPitch) {
            MIN_PITCH + pitchRandom.nextFloat() * (MAX_PITCH - MIN_PITCH)
        } else {
            1f
        }
        soundPool.play(sampleId, SFX_VOLUME, SFX_VOLUME, 1, 0, pitch)
    }

    fun playMenuMusic() {
        isMuseumDucking = false
        playMusicTrack(MusicTrack.MENU, layerIndex = 0)
    }

    fun startAdaptiveMusic(initialActiveLayerIndex: Int = 0) {
        isMuseumDucking = false
        playMusicTrack(MusicTrack.JAPAN, layerIndex = initialActiveLayerIndex)
    }

    /** Gently ducks the sketchbook music underneath the Museum video's ambient soundscape. */
    fun playMuseumUnderscore(track: MusicTrack = MusicTrack.JAPAN) {
        isMuseumDucking = true
        playMusicTrack(track, layerIndex = 0)
    }

    fun playMusicTrack(track: MusicTrack, layerIndex: Int = 0) {
        lastActiveLayerIndex = layerIndex
        val targetVol = if (muted) 0f else targetVolumeFor(track, layerIndex, isMuseumDucking)

        if (activeTrack == track && musicPlayer != null) {
            isPausedByLifecycle = false
            runCatching { if (musicPlayer?.isPlaying == false) musicPlayer?.start() }
            fadeVolumeTo(targetVol)
            return
        }

        stopMusic()
        val rawRes = when (track) {
            MusicTrack.MENU -> R.raw.music_menu_espresso_brown
            MusicTrack.JAPAN -> R.raw.music_japan_koto
        }
        val player = runCatching { MediaPlayer.create(appContext, rawRes) }.getOrNull() ?: return
        player.isLooping = true
        player.setVolume(0f, 0f)
        musicPlayer = player
        activeTrack = track
        currentVolume = 0f
        isPausedByLifecycle = false
        runCatching { player.start() }
        fadeVolumeTo(targetVol)
    }

    fun setActiveMusicLayer(activeLayerIndex: Int) {
        lastActiveLayerIndex = activeLayerIndex
        if (musicPlayer == null) return
        val targetVol = if (muted) 0f else targetVolumeFor(activeTrack, activeLayerIndex, isMuseumDucking)
        fadeVolumeTo(targetVol)
    }

    fun pauseMusic() {
        isPausedByLifecycle = true
        runCatching { if (musicPlayer?.isPlaying == true) musicPlayer?.pause() }
    }

    fun resumeMusic() {
        if (!isPausedByLifecycle) return
        isPausedByLifecycle = false
        runCatching { if (musicPlayer?.isPlaying == false) musicPlayer?.start() }
    }

    fun stopMusic(onlyIfTrack: MusicTrack? = null) {
        if (onlyIfTrack != null && activeTrack != onlyIfTrack) return
        fadeJob?.cancel()
        runCatching {
            musicPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        musicPlayer = null
        activeTrack = null
        currentVolume = 0f
        isPausedByLifecycle = false
    }

    fun release() {
        stopMusic()
        soundPool.release()
        scope.cancel()
    }

    private fun targetVolumeFor(track: MusicTrack?, layerIndex: Int, duckedForMuseum: Boolean): Float = when {
        track == null -> 0f
        duckedForMuseum -> MUSEUM_UNDERSCORE_VOLUME
        track == MusicTrack.MENU -> MENU_VOLUME
        else -> LAYER_VOLUMES[layerIndex.coerceIn(0, LAYER_VOLUMES.lastIndex)]
    }

    private fun fadeVolumeTo(targetVolume: Float) {
        val player = musicPlayer ?: return
        fadeJob?.cancel()
        val startVolume = currentVolume
        fadeJob = scope.launch {
            for (step in 1..FADE_STEPS) {
                val fraction = step.toFloat() / FADE_STEPS.toFloat()
                val vol = startVolume + (targetVolume - startVolume) * fraction
                currentVolume = vol
                runCatching { player.setVolume(vol, vol) }
                delay(FADE_STEP_DELAY_MS)
            }
        }
    }

    companion object {
        private const val DEFAULT_PITCH_SEED = 42_019L
        private const val MAX_SFX_STREAMS = 6
        private const val SFX_VOLUME = 0.85f
        private const val MIN_PITCH = 0.94f
        private const val MAX_PITCH = 1.06f
        private const val FADE_STEPS = 16
        private const val FADE_STEP_DELAY_MS = 45L
        private const val MENU_VOLUME = 0.42f
        private const val MUSEUM_UNDERSCORE_VOLUME = 0.20f
        private val LAYER_VOLUMES = floatArrayOf(0.40f, 0.48f, 0.56f)
    }
}
