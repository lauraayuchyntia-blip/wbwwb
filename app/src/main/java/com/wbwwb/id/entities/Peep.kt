package com.wbwwb.id.entities

import android.graphics.Canvas
import android.graphics.Paint
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.MovieClip
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

open class Peep(scene: GameWorldScene) : Prop(scene) {
    override val className: String = "Peep"

    val drawingScale = 0.65f
    var peepType: String = "???"
    var hop: Float = Random.nextFloat()
    protected var lastHop: Float = hop

    var speed: Float = 1f + Random.nextFloat() * 0.5f
    var direction: Float = Random.nextFloat() * GameConfig.TAU
    var velX: Float = 0f
    var velY: Float = 0f
    var flip: Float = 1f

    var isWalking: Boolean = true
    var loopBounds: Boolean = true

    var bounce: Float = 1f
    var bounceVel: Float = 0f
    var bounceAcc: Float = 0.2f
    var bounceDamp: Float = 0.6f

    var goThroughSpots: Boolean = false
    var pauseAnimsWhenNotWatching: Boolean = false
    var isWatching: Boolean = false

    var shocked: Boolean = false
    var confused: Boolean = false
    var offended: Boolean = false
    var wearingHat: Boolean = false
    var isShouting: Boolean = false
    var isSmug: Boolean = false

    protected val clips = mutableListOf<MovieClip>()
    private class AnimCall(var ticks: Int, val action: () -> Unit)
    private val animCalls = mutableListOf<AnimCall>()

    init {
        x = Random.nextFloat() * GameConfig.WIDTH
        y = Random.nextFloat() * GameConfig.HEIGHT
        width = 80f * drawingScale
        height = 120f * drawingScale
        startWalking()
    }

    fun addClip(spriteKey: String, anchorX: Float = 0.5f, anchorY: Float = 1.0f): MovieClip {
        val mc = scene.host.assets.makeMovieClip(spriteKey, anchorX, anchorY)
        mc.scaleX = drawingScale
        mc.scaleY = drawingScale
        clips.add(mc)
        return mc
    }

    fun setTimeout(ticks: Int, action: () -> Unit) {
        animCalls.add(AnimCall(ticks.coerceAtLeast(1), action))
    }

    fun clearAnims() {
        animCalls.clear()
    }

    open fun startWalking() {
        isWalking = true
        speed = 1f + Random.nextFloat() * 0.5f
        direction = Random.nextFloat() * GameConfig.TAU
        onStartWalking()
    }

    open fun onStartWalking() {}

    open fun stopWalking(halt: Boolean = false) {
        if (halt) {
            velX = 0f
            velY = 0f
        }
        isWalking = false
        hop = 0f
    }

    open fun watchTV() {}
    open fun getOuttaTV() {}
    open fun onUpdatePeep() {}

    open fun walkAnim() {
        hop += speed / 40f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f

        val t = hop * GameConfig.TAU
        rotation = sin(t) * 0.1f
        pivotY = abs(sin(t)) * 10f

        if (lastHop < 0.5f && hop >= 0.5f) bounce = 1.2f
        if (lastHop > 0.9f && hop <= 0.1f) bounce = 1.2f
    }

    open fun standAnim() {
        rotation = 0f
        pivotY = 0f
    }

    override fun update() {
        val vx = if (isWalking) cos(direction) * speed else 0f
        val vy = if (isWalking) sin(direction) * speed else 0f

        velX = velX * 0.9f + vx * 0.1f
        velY = velY * 0.9f + vy * 0.1f
        x += velX
        y += velY

        if (loopBounds) {
            val margin = 50f
            if (x < -margin) x = GameConfig.WIDTH + margin
            if (x > GameConfig.WIDTH + margin) x = -margin
            if (y < 0f) y = GameConfig.HEIGHT + margin * 2f
            if (y > GameConfig.HEIGHT + margin * 2f) y = 0f
        }

        if (!goThroughSpots) {
            for (spot in scene.avoidSpots) {
                val dx = spot.x - x
                val dy = spot.y - y
                if (dx * dx + dy * dy < spot.radius * spot.radius) {
                    direction = atan2(dy, dx) + PI.toFloat()
                }
            }
        }

        if (!(pauseAnimsWhenNotWatching && scene.director.isWatchingTV)) {
            if (animCalls.isNotEmpty()) {
                val ready = mutableListOf<AnimCall>()
                val it = animCalls.iterator()
                while (it.hasNext()) {
                    val c = it.next()
                    c.ticks--
                    if (c.ticks <= 0) {
                        it.remove()
                        ready.add(c)
                    }
                }
                for (r in ready) r.action()
            }
        }

        if (isWalking) walkAnim() else standAnim()

        bounceVel += (1f - bounce) * bounceAcc
        bounce += bounceVel
        bounceVel *= bounceDamp
        scaleX = bounce * flip
        scaleY = 1f / bounce.coerceAtLeast(0.2f)

        lastHop = hop
        onUpdatePeep()
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scaleX, scaleY)
        canvas.rotate(Math.toDegrees(rotation.toDouble()).toFloat())
        canvas.translate(0f, -pivotY)
        for (mc in clips) {
            mc.draw(canvas, paint)
        }
        canvas.restore()
    }

    fun touchingPeeps(radius: Float, filter: ((Peep) -> Boolean)? = null): List<Peep> {
        val r2 = radius * radius
        val out = mutableListOf<Peep>()
        for (other in scene.world.peeps) {
            if (other === this || other.dead) continue
            val dx = other.x - x
            val dy = (other.y - y) * 2f
            if (dx * dx + dy * dy < r2) {
                if (filter == null || filter(other)) {
                    out.add(other)
                }
            }
        }
        return out
    }

    fun stayWithinRect(l: Float, r: Float, t: Float, b: Float, turn: Float) {
        if (x < l && velX < 0f) direction += turn
        if (x > r && velX > 0f) direction += turn
        if (y < t && velY < 0f) direction += turn
        if (y > b && velY > 0f) direction += turn
    }
}
