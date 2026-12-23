package com.wbwwb.id.entities

import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.MovieClip
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

open class NormalPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "NormalPeep"

    var hatMC: MovieClip = addClip("hat")
    var bodyMC: MovieClip = addClip("body")
    var faceMC: MovieClip = addClip("face")

    var stunned: Boolean = false
    private var doubles: Int = 0

    open fun setType(type: String) {
        peepType = type
        bodyMC.gotoAndStop(if (type == "circle") 0 else 1)
    }

    override fun onUpdatePeep() {
        doubles = (doubles + 1) % 3
        if (doubles == 0 && className == "NormalPeep") {
            var frame = hatMC.currentFrame
            if (wearingHat && frame < 15) {
                frame++
                hatMC.gotoAndStop(frame)
                if (frame == 11) {
                    bounce = 1.6f
                    scene.host.sound.playSfx("squeak")
                }
                if (frame == 15) faceMC.gotoAndStop(6)
            }
            if (!wearingHat && frame >= 15) {
                frame++
                hatMC.gotoAndStop(frame)
                if (frame >= 26) hatMC.gotoAndStop(0)
            }
        }
    }

    fun beStunned() {
        stunned = true
        stopWalking()
        faceMC.gotoAndStop(3)
    }

    override fun startWalking() {
        if (stunned) return
        super.startWalking()
    }

    fun beShocked() {
        shocked = true
        stopWalking()
        bounce = 2f
        faceMC.gotoAndStop(3)
        setTimeout(GameConfig.secToTicks(2f)) {
            faceMC.gotoAndStop(0)
            startWalking()
            shocked = false
        }
    }

    fun beConfused(target: Peep) {
        flip = if (target.x > x) 1f else -1f
        confused = true
        stopWalking()
        bounce = 1.1f
        faceMC.gotoAndStop(2)
        setTimeout(GameConfig.secToTicks(0.2f)) {
            faceMC.gotoAndStop(4)
        }
        setTimeout(GameConfig.secToTicks(2.2f)) {
            faceMC.gotoAndStop(2)
            setTimeout(GameConfig.secToTicks(0.2f)) {
                faceMC.gotoAndStop(0)
            }
            startWalking()
            confused = false
        }
    }

    fun beOffended(target: Peep) {
        flip = if (target.x > x) 1f else -1f
        offended = true
        stopWalking()
        clearAnims()

        bounce = 1.2f
        faceMC.gotoAndStop(2)
        setTimeout(GameConfig.secToTicks(0.15f)) {
            faceMC.gotoAndStop(0)
        }
        setTimeout(GameConfig.secToTicks(1.2f)) {
            bounce = 1.2f
            faceMC.gotoAndStop(2)
            setTimeout(GameConfig.secToTicks(0.15f)) {
                faceMC.gotoAndStop(5)
            }
        }
        setTimeout(GameConfig.secToTicks(3f)) {
            startWalking()
        }
        setTimeout(GameConfig.secToTicks(8f)) {
            faceMC.gotoAndStop(2)
            setTimeout(GameConfig.secToTicks(0.2f)) {
                faceMC.gotoAndStop(0)
                offended = false
            }
        }
    }

    fun wearHat() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        faceMC.gotoAndStop(1)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME + Random.nextFloat() * 0.4f
        isWatching = true

        val hatTime = Director.ZOOM_OUT_1_TIME + (abs(x - tv.x) - 60f) / 100f
        setTimeout(GameConfig.secToTicks(hatTime.coerceAtLeast(0.1f))) {
            wearingHat = true
        }
        setTimeout(GameConfig.secToTicks(waitSec + 1f)) {
            isWatching = false
            bounce = 1.2f
            startWalking()
        }
    }

    fun takeOffHat(instant: Boolean = false) {
        clearAnims()
        if (!instant) {
            val tv = scene.tv ?: return
            stopWalking(true)
            faceMC.gotoAndStop(1)
            flip = if (tv.x > x) 1f else -1f
            val waitSec = 4f * GameConfig.BEAT + Random.nextFloat() * 0.4f
            isWatching = true

            setTimeout(GameConfig.secToTicks(GameConfig.BEAT * 1.75f + Random.nextFloat() * 0.75f)) {
                wearingHat = false
                bounce = 1.1f
                faceMC.gotoAndStop(2)
                setTimeout(GameConfig.secToTicks(0.2f)) {
                    faceMC.gotoAndStop(7)
                }
            }
            setTimeout(GameConfig.secToTicks(waitSec + 0.06f)) {
                isWatching = false
                bounce = 1.2f
                startWalking()
                faceMC.gotoAndStop(0)
            }
        } else {
            faceMC.gotoAndStop(0)
            hatMC.gotoAndStop(0)
            wearingHat = false
        }
    }

    override fun getOuttaTV() {
        shocked = false
        confused = false
        val gx = GameConfig.WIDTH / 2f
        val gy = GameConfig.HEIGHT / 2f
        val cw = 220f
        val ch = 110f
        var tries = 0
        while (x > gx - cw && x < gx + cw && y > gy - ch && y < gy + ch + 80f && tries < 30) {
            x = Random.nextFloat() * GameConfig.WIDTH
            y = Random.nextFloat() * GameConfig.HEIGHT
            tries++
        }
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME
        stopWalking(true)
        setTimeout(GameConfig.secToTicks(waitSec)) {
            startWalking()
        }
    }

    override fun watchTV() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        faceMC.gotoAndStop(1)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME + Random.nextFloat() * 0.4f
        isWatching = true

        setTimeout(GameConfig.secToTicks(waitSec)) {
            isWatching = false
            faceMC.gotoAndStop(2)
            bounce = 1.2f
        }
        setTimeout(GameConfig.secToTicks(waitSec + 0.06f)) {
            faceMC.gotoAndStop(0)
            startWalking()
        }
    }
}

class HatPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "HatPeep"
    private val bodyClip = addClip("hatguy")

    init {
        bodyClip.gotoAndStop(0)
    }

    override fun onUpdatePeep() {
        stayWithinRect(100f, 860f, 100f, 480f, 0.05f)
    }

    override fun walkAnim() {
        hop += speed / 40f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        val t = hop * GameConfig.TAU
        rotation = sin(t) * 0.2f
        pivotY = abs(sin(t)) * 7f
    }
}

class LoverPeep(scene: GameWorldScene) : NormalPeep(scene) {
    override val className: String = "LoverPeep"
    private val loveHatMC: MovieClip
    private val shirtMC: MovieClip

    var follows: LoverPeep? = null
    var isEmbarrassed: Boolean = false

    init {
        clips.remove(hatMC)
        loveHatMC = addClip("lovehat")
        shirtMC = addClip("lover_shirt")
        faceMC.gotoAndStop(8)
        x = 1000f
        y = 580f
        direction = 3.3f
        speed = 1.3f
        stopWalking()
        setTimeout(GameConfig.secToTicks(GameConfig.BEAT * 4f)) {
            startWalking()
        }
    }

    fun hideHat() {
        loveHatMC.visible = false
    }

    override fun setType(type: String) {
        super.setType(type)
        shirtMC.gotoAndStop(if (type == "circle") 0 else 1)
    }

    fun follow(target: LoverPeep) {
        follows = target
        x = target.x
        y = target.y
    }

    override fun onStartWalking() {
        direction = 3.3f
        speed = 1.3f
    }

    override fun walkAnim() {
        if (follows != null) hop += speed / 120f
        super.walkAnim()
    }

    override fun onUpdatePeep() {
        val f = follows
        if (f != null) {
            var tx = f.x - cos(f.direction) * 20f
            var ty = f.y - sin(f.direction) * 20f
            val margin = 50f
            var dx = tx - x
            while (dx > 300f) { tx -= GameConfig.WIDTH + margin * 2f; dx = tx - x }
            while (dx < -300f) { tx += GameConfig.WIDTH + margin * 2f; dx = tx - x }
            var dy = ty - y
            while (dy > 300f) { ty -= GameConfig.HEIGHT + margin * 2f; dy = ty - y }
            while (dy < -300f) { ty += GameConfig.HEIGHT + margin * 2f; dy = ty - y }
            direction = atan2(dy, dx)
        }
        if (f != null && isEmbarrassed && x > 1100f) {
            f.kill()
            kill()
        }
        if (f != null && x < -500f) {
            f.kill()
            kill()
        }
    }

    fun makeEmbarrassed() {
        clearAnims()
        val tv = scene.tv ?: return
        x = tv.x + if (peepType == "square") 80f else 120f
        y = tv.y - 5f - Random.nextFloat()
        stopWalking(true)
        faceMC.gotoAndStop(9)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = 3.7f * GameConfig.BEAT
        isWatching = true

        setTimeout(GameConfig.secToTicks(waitSec)) {
            isWatching = false
            faceMC.gotoAndStop(10)
            bounce = 1.2f
        }
        setTimeout(GameConfig.secToTicks(waitSec + 0.06f)) {
            isEmbarrassed = true
            faceMC.gotoAndStop(11)
            startWalking()
            loopBounds = false
            direction = 0f
            speed = 3f
        }
    }
}

class CrazyPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "CrazyPeep"
    private val bodyMC = addClip("hangry", anchorX = 0.33f, anchorY = 1.0f)

    private var metaGracePeriod = GameConfig.secToTicks(GameConfig.BEAT * 3.5f)
    private var wanderGracePeriod = GameConfig.secToTicks(2f)
    private var gracePeriod = GameConfig.secToTicks(4.5f)
    private var wander = 0f
    private var doubles = 0
    private var loopScreaming = -1

    init {
        x = 1200f
        y = 330f
        direction = PI.toFloat()
        loopBounds = false
        speed = 0f
    }

    override fun onStartWalking() {
        speed = 2f
    }

    override fun onUpdatePeep() {
        if (metaGracePeriod > 0) {
            metaGracePeriod--
            if (metaGracePeriod == 0) onStartWalking()
            return
        }
        if (gracePeriod > 0) gracePeriod--
        if (wanderGracePeriod > 0) wanderGracePeriod--

        doubles = (doubles + 1) % 2

        if (wanderGracePeriod <= 0) {
            direction += wander
            if (Random.nextFloat() < 0.05f) {
                wander = Random.nextFloat() * 0.1f - 0.05f
            }
            stayWithinRect(100f, 860f, 100f, 480f, 0.15f)
        }

        if (gracePeriod <= 0) {
            val closeTo = touchingPeeps(50f) { it.isWalking && it is NormalPeep }
            if (closeTo.isNotEmpty() && isWalking) {
                isWalking = false
                bodyMC.gotoAndStop(10)
                loopScreaming = 2
                direction += PI.toFloat()
                scene.host.sound.playSfx("scream")
                gracePeriod = GameConfig.secToTicks(1f)
                for (other in closeTo) {
                    if (other is NormalPeep && other.isWalking) {
                        other.velX = flip * 10f
                        other.flip = -flip
                        other.beShocked()
                    }
                }
            }
        }
    }

    override fun walkAnim() {
        hop += speed / 50f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        val t = hop * PI.toFloat()
        pivotY = abs(sin(t)) * 20f
        rotation = 0f

        if (doubles == 0) {
            var next = bodyMC.currentFrame + 1
            if (next > 9) next = 0
            bodyMC.gotoAndStop(next)
        }
    }

    override fun standAnim() {
        rotation = 0f
        pivotY = 0f
        if (doubles == 0) {
            var next = bodyMC.currentFrame + 1
            if (loopScreaming > 0) {
                if (next > 19) {
                    next = 16
                    loopScreaming--
                }
            } else {
                if (next > 20) {
                    next = 0
                    isWalking = true
                    loopScreaming--
                }
            }
            bodyMC.gotoAndStop(next)
        }
    }

    fun isScreaming(): Boolean = loopScreaming >= 0
}

class NervousPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "NervousPeep"
    private val bodyMC = addClip("body")
    private val faceMC = addClip("face_nervous")

    private var mode = -1
    private val MODE_STARE = 0
    private val MODE_BLINK = 1
    private val MODE_SHOCKED = 2
    private val MODE_RUNAWAY = 3
    private val MODE_CALMDOWN = 4
    private var doubles = 0
    private var nervousShocked = false

    init {
        peepType = "circle"
        bodyMC.gotoAndStop(0)
        faceMC.gotoAndStop(0)
    }

    override fun onStartWalking() {
        speed = 0.8f
    }

    override fun onUpdatePeep() {
        doubles = (doubles + 1) % 3
        stayWithinRect(150f, 810f, 150f, 450f, 0.05f)

        val frame = faceMC.currentFrame
        if (doubles == 0) {
            when (mode) {
                MODE_STARE -> if (frame < 3) faceMC.gotoAndStop(frame + 1)
                MODE_BLINK -> {
                    when {
                        frame < 6 -> faceMC.gotoAndStop(frame + 1)
                        frame == 6 -> if (Random.nextFloat() < 0.05f) faceMC.gotoAndStop(7)
                        frame < 10 -> faceMC.gotoAndStop(frame + 1)
                        frame == 10 -> if (Random.nextFloat() < 0.05f) faceMC.gotoAndStop(11)
                        frame < 16 -> faceMC.gotoAndStop(frame + 1)
                        frame == 16 -> faceMC.gotoAndStop(6)
                    }
                }
                MODE_SHOCKED -> if (frame < 22) faceMC.gotoAndStop(frame + 1)
                MODE_RUNAWAY -> if (frame < 25) faceMC.gotoAndStop(frame + 1)
                MODE_CALMDOWN -> {
                    if (frame < 29) {
                        faceMC.gotoAndStop(frame + 1)
                    } else {
                        faceMC.gotoAndStop(6)
                        mode = MODE_BLINK
                        nervousShocked = false
                    }
                }
            }
        }

        if (!nervousShocked) {
            val closeTo = touchingPeeps(90f) { it.isWalking && it.peepType == "square" }
            if (closeTo.isNotEmpty() && isWalking) {
                mode = MODE_SHOCKED
                isWalking = false
                faceMC.gotoAndStop(17)
                nervousShocked = true
                scene.host.sound.playSfx("peep_gasp")

                flip = if (closeTo[0].x > x) 1f else -1f
                bounce = 1.5f
                velX = -flip * 5f

                for (other in closeTo) {
                    if (other is NormalPeep && other.isWalking) other.beConfused(this)
                }

                setTimeout(GameConfig.secToTicks(1f)) {
                    scene.host.sound.playSfx("peep_hngh", 0.6f)
                    mode = MODE_RUNAWAY
                    flip *= -1f
                    bounce = 1.5f
                    startWalking()
                    speed = 3.5f
                    direction = if (flip > 0f) 0f else PI.toFloat()

                    setTimeout(GameConfig.secToTicks(3f)) {
                        mode = MODE_CALMDOWN
                        onStartWalking()
                    }
                }
            }
        }
    }

    override fun watchTV() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME
        setTimeout(GameConfig.secToTicks(GameConfig.BEAT * 2f)) {
            bounce = 1.6f
            mode = MODE_STARE
            scene.host.sound.playSfx("squeak")
        }
        setTimeout(GameConfig.secToTicks(waitSec)) {
            bounce = 1.3f
            mode = MODE_BLINK
        }
        setTimeout(GameConfig.secToTicks(waitSec + 1f)) {
            startWalking()
        }
    }

    fun isScared(): Boolean = nervousShocked
}

class SnobbyPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "SnobbyPeep"
    private val bodyMC = addClip("body")
    private val faceMC = addClip("face_snobby", anchorX = 0.5f, anchorY = 1.25f)
    private val wordMC = addClip("face_snobby_hmph", anchorX = 0.5f, anchorY = 1.25f)

    private var doubles = 0
    private var mode = -1
    private val MODE_STARE = 0
    private val MODE_BLINK = 1
    private val MODE_SMUG = 2
    private val MODE_HMPH = 3
    private val MODE_POP = 4
    private val MODE_AWAY = 5
    private var gracePeriod = -1

    init {
        peepType = "square"
        bodyMC.gotoAndStop(1)
        faceMC.gotoAndStop(0)
        wordMC.gotoAndStop(0)
    }

    override fun onUpdatePeep() {
        doubles = (doubles + 1) % 3
        stayWithinRect(100f, 860f, 100f, 480f, 0.05f)
        wordMC.scaleX = flip * drawingScale

        var frame = faceMC.currentFrame
        if (doubles == 0) {
            when (mode) {
                MODE_STARE -> if (frame < 3) faceMC.gotoAndStop(frame + 1)
                MODE_BLINK -> if (frame < 7) faceMC.gotoAndStop(frame + 1)
                MODE_SMUG -> if (frame < 14) faceMC.gotoAndStop(frame + 1)
                MODE_HMPH -> {
                    if (frame < 20) {
                        frame++
                        faceMC.gotoAndStop(frame)
                        if (frame >= 18) {
                            val nextWord = if (wordMC.currentFrame == 0) 1 else (wordMC.currentFrame % 3) + 1
                            wordMC.gotoAndStop(nextWord)
                        }
                    }
                }
                MODE_POP -> {
                    wordMC.gotoAndStop(0)
                    if (frame < 25) faceMC.gotoAndStop(frame + 1)
                }
                MODE_AWAY -> {
                    if (frame < 29) {
                        faceMC.gotoAndStop(frame + 1)
                    } else {
                        faceMC.gotoAndStop(7)
                        mode = MODE_BLINK
                        isSmug = false
                    }
                }
            }
        }

        if (!isSmug) {
            if (gracePeriod <= 0) {
                val closeTo = touchingPeeps(90f) { !it.offended && it.peepType == "circle" }
                if (closeTo.isNotEmpty() && isWalking) {
                    flip = if (closeTo[0].x > x) 1f else -1f
                    bounce = 1.5f
                    mode = MODE_SMUG
                    isWalking = false
                    scene.host.sound.playSfx("peep_huh")

                    for (other in closeTo) {
                        if (other is NormalPeep && !other.offended) other.beOffended(this)
                    }

                    setTimeout(GameConfig.secToTicks(0.9f)) {
                        mode = MODE_HMPH
                        isSmug = true
                        scene.host.sound.playSfx("peep_hmph")

                        setTimeout(GameConfig.secToTicks(1.4f)) {
                            mode = MODE_POP
                            setTimeout(GameConfig.secToTicks(0.8f)) {
                                flip *= -1f
                                startWalking()
                                direction = (if (flip > 0f) 0f else PI.toFloat()) + (Random.nextFloat() * 0.2f - 0.1f)
                                mode = MODE_AWAY
                                gracePeriod = 60
                            }
                        }
                    }
                }
            } else {
                gracePeriod--
            }
        }
    }

    override fun watchTV() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME
        setTimeout(GameConfig.secToTicks(GameConfig.BEAT * 2f)) {
            bounce = 1.6f
            mode = MODE_STARE
            scene.host.sound.playSfx("squeak")
        }
        setTimeout(GameConfig.secToTicks(waitSec)) {
            bounce = 1.3f
            mode = MODE_BLINK
        }
        setTimeout(GameConfig.secToTicks(waitSec + 1f)) {
            startWalking()
        }
    }
}
