package com.wbwwb.id.engine

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.ceil
import kotlin.math.pow

enum class ControlMode(val id: Int) {
    DIRECT(0),
    VIRTUAL(1),
    BOTH(2);

    companion object {
        fun fromId(id: Int): ControlMode = values().firstOrNull { it.id == id } ?: BOTH
    }
}

object GameConfig {
    const val WIDTH = 960f
    const val HEIGHT = 540f
    const val FPS = 60
    const val BEAT = 1.0f
    const val TAU = (Math.PI * 2.0).toFloat()

    // In ticks at 60 FPS
    fun secToTicks(seconds: Float): Int = ceil(FPS * seconds).toInt().coerceAtLeast(1)

    // Easing functions matching TweenJS Ease
    fun easeLinear(t: Float): Float = t.coerceIn(0f, 1f)

    fun easeQuadInOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f) * 2f
        return if (x < 1f) 0.5f * x * x else -0.5f * ((x - 1f) * (x - 3f) - 1f)
    }

    fun easeCubicInOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f) * 2f
        return if (x < 1f) 0.5f * x * x * x else 0.5f * ((x - 2f).pow(3) + 2f)
    }

    fun easeCircInOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f) * 2f
        return if (x < 1f) {
            -0.5f * (kotlin.math.sqrt((1f - x * x).coerceAtLeast(0f)) - 1f)
        } else {
            val y = x - 2f
            0.5f * (kotlin.math.sqrt((1f - y * y).coerceAtLeast(0f)) + 1f)
        }
    }
}

class UserPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbwwb_id_prefs", Context.MODE_PRIVATE)

    var controlMode: ControlMode
        get() = ControlMode.fromId(prefs.getInt("control_mode", ControlMode.BOTH.id))
        set(value) = prefs.edit().putInt("control_mode", value.id).apply()

    var soundMuted: Boolean
        get() = prefs.getBoolean("sound_muted", false)
        set(value) = prefs.edit().putBoolean("sound_muted", value).apply()

    var buttonScale: Float
        get() = prefs.getFloat("button_scale", 1.0f)
        set(value) = prefs.edit().putFloat("button_scale", value.coerceIn(0.75f, 1.35f)).apply()

    var joystickX: Float
        get() = prefs.getFloat("joy_x", 0.13f)
        set(value) = prefs.edit().putFloat("joy_x", value.coerceIn(0.06f, 0.45f)).apply()

    var joystickY: Float
        get() = prefs.getFloat("joy_y", 0.74f)
        set(value) = prefs.edit().putFloat("joy_y", value.coerceIn(0.25f, 0.90f)).apply()

    var shutterX: Float
        get() = prefs.getFloat("shutter_x", 0.87f)
        set(value) = prefs.edit().putFloat("shutter_x", value.coerceIn(0.55f, 0.94f)).apply()

    var shutterY: Float
        get() = prefs.getFloat("shutter_y", 0.74f)
        set(value) = prefs.edit().putFloat("shutter_y", value.coerceIn(0.25f, 0.90f)).apply()

    fun resetPositions() {
        prefs.edit()
            .putFloat("joy_x", 0.13f)
            .putFloat("joy_y", 0.74f)
            .putFloat("shutter_x", 0.87f)
            .putFloat("shutter_y", 0.74f)
            .putFloat("button_scale", 1.0f)
            .apply()
    }
}

/**
 * Simple tick-based task scheduler replacing TweenJS wait/call/to chains.
 */
class TickScheduler {
    private class Task(var ticksLeft: Int, val action: () -> Unit)
    private class Anim(
        var elapsed: Int,
        val duration: Int,
        val easing: (Float) -> Float,
        val onStep: (Float) -> Unit,
        val onDone: (() -> Unit)?
    )

    private val tasks = mutableListOf<Task>()
    private val anims = mutableListOf<Anim>()

    fun after(seconds: Float, action: () -> Unit) {
        tasks.add(Task(GameConfig.secToTicks(seconds), action))
    }

    fun afterTicks(ticks: Int, action: () -> Unit) {
        tasks.add(Task(ticks.coerceAtLeast(1), action))
    }

    fun animate(
        seconds: Float,
        easing: (Float) -> Float = GameConfig::easeLinear,
        onStep: (Float) -> Unit,
        onDone: (() -> Unit)? = null
    ) {
        val dur = GameConfig.secToTicks(seconds)
        anims.add(Anim(0, dur, easing, onStep, onDone))
    }

    fun update() {
        if (tasks.isNotEmpty()) {
            val ready = mutableListOf<Task>()
            val it = tasks.iterator()
            while (it.hasNext()) {
                val t = it.next()
                t.ticksLeft--
                if (t.ticksLeft <= 0) {
                    it.remove()
                    ready.add(t)
                }
            }
            for (r in ready) r.action()
        }

        if (anims.isNotEmpty()) {
            val done = mutableListOf<Anim>()
            val it = anims.iterator()
            while (it.hasNext()) {
                val a = it.next()
                a.elapsed++
                val progress = (a.elapsed.toFloat() / a.duration.toFloat()).coerceIn(0f, 1f)
                a.onStep(a.easing(progress))
                if (a.elapsed >= a.duration) {
                    it.remove()
                    done.add(a)
                }
            }
            for (d in done) d.onDone?.invoke()
        }
    }

    fun clear() {
        tasks.clear()
        anims.clear()
    }
}
