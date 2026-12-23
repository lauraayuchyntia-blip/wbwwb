package com.wbwwb.id.entities

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.MovieClip
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class Cricket(scene: GameWorldScene) : Prop(scene) {
    override val className: String = "Cricket"
    val mc: MovieClip = scene.host.assets.makeMovieClip("cricket", 0.5f, 1.0f)
    private val drawingScale = 0.25f

    private var mode = 0
    var flip = 1f
    private val period = 10
    private var breathe = Random.nextInt(period)
    private var hop = 0f
    private var zPos = 0f
    var hopAwayTimeout = -1

    init {
        mc.scaleX = drawingScale
        mc.scaleY = drawingScale
        width = 137f * drawingScale
        height = 137f * drawingScale
    }

    fun watchTV() {
        val tv = scene.tv ?: return
        x = tv.x + 100f
        y = tv.y
        flip = -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME + 2.3f
        hopAwayTimeout = GameConfig.secToTicks(waitSec)
    }

    override fun update() {
        if (mode == 0) {
            breathe++
            if (breathe > period + 10) breathe = 0
            if (breathe > period) {
                val s = when (breathe % 4) {
                    0 -> 1.1f
                    2 -> 0.9f
                    else -> 1.0f
                }
                mc.scaleX = drawingScale * s
                mc.scaleY = drawingScale / s
            } else {
                mc.scaleX = drawingScale
                mc.scaleY = drawingScale
            }
        }
        if (hopAwayTimeout > 0) {
            hopAwayTimeout--
            if (hopAwayTimeout == 0) mode = 1
        }
        if (mode == 1) {
            val tv = scene.tv
            flip = 1f
            x += 3.5f
            hop += 0.1570795f
            zPos = -abs(sin(hop)) * 100f
            if (tv != null) y = tv.y
        }
        if (x > GameConfig.WIDTH + 50f) kill()
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y + zPos)
        mc.scaleX = flip * abs(mc.scaleX)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class Candlelight(scene: GameWorldScene, px: Float, py: Float) : Prop(scene) {
    private val mc: MovieClip = scene.host.assets.makeMovieClip("candlelight", 0.5f, 0.5f)
    private var timer = Random.nextInt(3)

    init {
        x = px
        y = py
        mc.scaleX = 0.5f
        mc.scaleY = 0.5f
        mc.gotoAndStop(Random.nextInt(mc.totalFrames))
    }

    override fun update() {
        timer = (timer + 1) % 3
        if (timer == 0) {
            mc.gotoAndStop((mc.currentFrame + 1) % mc.totalFrames)
        }
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class LoversWatching(scene: GameWorldScene, type: String) : Prop(scene) {
    private val mc: MovieClip = scene.host.assets.makeMovieClip("lovers_watching", 0.5f, 1.0f)

    init {
        mc.scaleX = 0.5f
        mc.scaleY = 0.5f
        if (type == "circle") {
            x = GameConfig.WIDTH / 2f - 60f
            mc.gotoAndStop(0)
        } else {
            x = GameConfig.WIDTH / 2f + 60f
            mc.gotoAndStop(1)
        }
        y = GameConfig.HEIGHT / 2f + 85f
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class Blood(scene: GameWorldScene) : Prop(scene) {
    private val mc: MovieClip = scene.host.assets.makeMovieClip("blood", 0.5f, 0.5f)
    private var scale = 0f
    private var targetScale = 0.5f

    fun initBlood(px: Float, py: Float) {
        x = px
        y = py
        mc.gotoAndStop(Random.nextInt(mc.totalFrames))
        targetScale = 0.35f + Random.nextFloat() * 0.35f
        scale = 0.05f
    }

    override fun sortY(): Float = y - 1000f

    override fun update() {
        scale = scale * 0.85f + targetScale * 0.15f
        mc.scaleX = scale
        mc.scaleY = scale
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class Gore(scene: GameWorldScene) : Prop(scene) {
    private val mc: MovieClip = scene.host.assets.makeMovieClip("gore", 0.5f, 0.5f)
    private var vx = 0f
    private var vy = 0f
    private var vz = 0f
    private var zPos = 0f
    private var grounded = false
    private var rot = 0f
    private var vRot = 0f

    fun initGore(dir: Float, velocity: Float, px: Float, py: Float, pz: Float) {
        x = px
        y = py
        zPos = pz
        mc.scaleX = 0.5f
        mc.scaleY = 0.5f
        mc.gotoAndStop(Random.nextInt(mc.totalFrames))
        vx = cos(dir) * velocity
        vy = sin(dir) * velocity * 0.5f
        vz = -6f - Random.nextFloat() * 6f
        vRot = (Random.nextFloat() * 2f - 1f) * 18f
    }

    override fun update() {
        if (grounded) return
        x += vx
        y += vy
        zPos += vz
        vz += 0.8f
        rot += vRot
        if (zPos >= 0f) {
            zPos = 0f
            grounded = true
            val b = Blood(scene)
            b.initBlood(x, y)
            scene.world.addProp(b)
        }
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y + zPos)
        canvas.rotate(rot)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class DeadBody(scene: GameWorldScene) : Prop(scene) {
    private val mc: MovieClip = scene.host.assets.makeMovieClip("gore_bodies", 0.5f, 1.0f)
    private var vx = 0f
    private var vy = 0f
    private var vz = 0f
    private var zPos = 0f
    private var grounded = false
    private var flip = 1f

    fun initBody(dir: Float, velocity: Float, px: Float, py: Float, flipDir: Float, frame: Int) {
        x = px
        y = py
        zPos = -5f
        flip = flipDir
        mc.scaleX = 0.65f * flip
        mc.scaleY = 0.65f
        mc.gotoAndStop(frame.coerceIn(0, mc.totalFrames - 1))
        vx = cos(dir) * velocity
        vy = sin(dir) * velocity * 0.35f
        vz = -5f - velocity * 0.5f
    }

    override fun update() {
        if (grounded) return
        x += vx
        y += vy
        zPos += vz
        vz += 0.7f
        if (zPos >= 0f) {
            zPos = 0f
            grounded = true
            val b = Blood(scene)
            b.initBlood(x, y)
            scene.world.addProp(b)
        }
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y + zPos)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}

class ScreenShake(val scene: GameWorldScene) {
    private var intensity = 0f
    var baseAlpha = 0.15f
    private var snowAlpha = 0f
    private var active = false

    fun shake(amount: Float) {
        intensity = amount
        active = true
        snowAlpha = (baseAlpha + 0.35f).coerceIn(0f, 1f)
    }

    fun update() {
        if (active) {
            snowAlpha = snowAlpha * 0.95f + baseAlpha * 0.05f
        }
        if (intensity <= 0.5f) {
            scene.offX = 0f
            scene.offY = 0f
            intensity = 0f
        } else {
            scene.offX = scene.sceneScale * (Random.nextFloat() * 2f - 1f) * intensity
            scene.offY = scene.sceneScale * (Random.nextFloat() * 2f - 1f) * intensity
            intensity *= 0.95f
        }
    }

    fun renderSnow(canvas: Canvas, paint: Paint) {
        if (!active || snowAlpha <= 0.01f) return
        val snow = scene.host.assets.getBitmap("snow") ?: return
        val prev = paint.alpha
        paint.alpha = (snowAlpha * 255f).toInt().coerceIn(0, 255)
        val sx = (1f + Random.nextFloat() * 0.2f) * (if (Random.nextBoolean()) 1f else -1f)
        val sy = (1f + Random.nextFloat() * 0.2f) * (if (Random.nextBoolean()) 1f else -1f)
        canvas.save()
        canvas.translate(GameConfig.WIDTH / 2f - scene.offX, GameConfig.HEIGHT / 2f - scene.offY)
        canvas.scale(sx, sy)
        canvas.drawBitmap(snow, -snow.width / 2f, -snow.height / 2f, paint)
        canvas.restore()
        paint.alpha = prev
    }
}

class ScreenZoomOut(val scene: GameWorldScene) {
    var started = false
    var completed = false
    var scale = 1f
    val fullTimer = GameConfig.secToTicks(40f)
    var timer = fullTimer
    var onComplete: (() -> Unit)? = null

    fun start() {
        if (started) return
        started = true
    }

    fun update() {
        if (completed || !started) return
        scale *= 0.9996f
        scene.sceneScale = scale
        scene.sceneX = (GameConfig.WIDTH - GameConfig.WIDTH * scale) / 2f
        scene.sceneY = (GameConfig.HEIGHT - GameConfig.HEIGHT * scale) / 2f
        timer--
        if (timer <= 0) {
            completed = true
            onComplete?.invoke()
        }
    }

    fun renderLaptop(canvas: Canvas, paint: Paint) {
        if (!started) return
        val bmp = scene.host.assets.getBitmap("laptop") ?: return
        val offsetX = 816f
        val offsetY = 459f
        val lx = -offsetX - scene.offX / scene.sceneScale
        val ly = -offsetY - scene.offY / scene.sceneScale
        canvas.drawBitmap(bmp, lx, ly, paint)
    }
}
