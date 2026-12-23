package com.wbwwb.id.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import java.util.concurrent.ConcurrentHashMap

class SoundEngine(private val context: Context, private val prefs: UserPrefs) {
    private val sfxNames = listOf(
        "breaking_news",
        "cam_snap",
        "crickets",
        "gun_cock",
        "gunshot",
        "impact",
        "peep_gasp",
        "peep_hmph",
        "peep_hngh",
        "peep_huh",
        "scream",
        "shotgun",
        "shout",
        "squeak"
    )

    private val bgmMap = ConcurrentHashMap<String, MediaPlayer>()
    private val bgmTargetVol = ConcurrentHashMap<String, Float>()
    private val soundPool: SoundPool
    private val sfxIds = ConcurrentHashMap<String, Int>()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var loaded = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()
    }

    fun loadAll() {
        if (loaded) return
        for (name in sfxNames) {
            try {
                context.assets.openFd("sounds/$name.mp3").use { afd ->
                    val id = soundPool.load(afd, 1)
                    sfxIds[name] = id
                }
            } catch (_: Exception) {
                // Skip safely if asset unreadable
            }
        }
        loaded = true
    }

    fun playSfx(name: String, volume: Float = 1.0f) {
        if (prefs.soundMuted) return
        val id = sfxIds[name] ?: return
        val v = volume.coerceIn(0f, 1f)
        soundPool.play(id, v, v, 1, 0, 1.0f)
    }

    fun playBgm(name: String, loop: Boolean = true, initialVolume: Float = 1.0f) {
        stopBgm(name)
        try {
            val mp = MediaPlayer()
            context.assets.openFd("sounds/$name.mp3").use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.isLooping = loop
            mp.prepare()
            val v = if (prefs.soundMuted) 0f else initialVolume.coerceIn(0f, 1f)
            mp.setVolume(v, v)
            bgmTargetVol[name] = initialVolume.coerceIn(0f, 1f)
            bgmMap[name] = mp
            mp.start()
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    fun fadeBgm(name: String, from: Float, to: Float, durationMs: Long) {
        val mp = bgmMap[name] ?: return
        val steps = 20
        val stepDelay = (durationMs / steps).coerceAtLeast(16L)
        for (i in 0..steps) {
            val frac = i.toFloat() / steps.toFloat()
            val target = from + (to - from) * frac
            mainHandler.postDelayed({
                bgmTargetVol[name] = target
                val p = bgmMap[name] ?: return@postDelayed
                if (p === mp) {
                    try {
                        val v = if (prefs.soundMuted) 0f else target.coerceIn(0f, 1f)
                        p.setVolume(v, v)
                    } catch (_: Exception) {
                    }
                }
            }, i * stepDelay)
        }
    }

    fun stopBgm(name: String) {
        val mp = bgmMap.remove(name) ?: return
        bgmTargetVol.remove(name)
        try {
            if (mp.isPlaying) mp.stop()
            mp.release()
        } catch (_: Exception) {
        }
    }

    fun stopAllBgm() {
        val keys = bgmMap.keys.toList()
        for (k in keys) stopBgm(k)
    }

    fun setMuted(muted: Boolean) {
        prefs.soundMuted = muted
        for ((name, mp) in bgmMap) {
            try {
                val target = bgmTargetVol[name] ?: 1f
                val v = if (muted) 0f else target
                mp.setVolume(v, v)
            } catch (_: Exception) {
            }
        }
    }

    fun pauseAll() {
        for (mp in bgmMap.values) {
            try {
                if (mp.isPlaying) mp.pause()
            } catch (_: Exception) {
            }
        }
    }

    fun resumeAll() {
        for ((name, mp) in bgmMap) {
            try {
                val target = bgmTargetVol[name] ?: 1f
                val v = if (prefs.soundMuted) 0f else target
                mp.setVolume(v, v)
                if (!mp.isPlaying) mp.start()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopAllBgm()
        soundPool.release()
    }
}
