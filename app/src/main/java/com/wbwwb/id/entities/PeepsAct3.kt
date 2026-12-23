package com.wbwwb.id.entities

import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.MovieClip
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class AngryPeep(scene: GameWorldScene, type: String) : Peep(scene) {
    override val className: String = "AngryPeep"
    private val bodyMC = addClip("body")
    private val bodyRedMC = addClip("body_red")
    private val faceMC = addClip("face_angry", anchorX = 0.333f, anchorY = 1.0f)

    private var doubles = 0
    private var mode = -1
    private val MODE_STARE = 0
    private val MODE_BLINK = 1
    private val MODE_SHOUT = 2
    private var gracePeriod = -1
    private var wander = 0f

    init {
        bodyRedMC.alpha = 0f
        faceMC.gotoAndStop(0)
        setType(type)
        onStartWalking()
    }

    fun setType(type: String) {
        peepType = type
        val frame = if (type == "circle") 0 else 1
        bodyMC.gotoAndStop(frame)
        bodyRedMC.gotoAndStop(frame)
    }

    override fun onStartWalking() {
        speed = 1.7f
    }

    override fun onUpdatePeep() {
        doubles = (doubles + 1) % 3
        direction += wander
        if (Random.nextFloat() < 0.05f) {
            wander = Random.nextFloat() * 0.1f - 0.05f
        }
        stayWithinRect(100f, 860f, 100f, 480f, 0.15f)

        val frame = faceMC.currentFrame
        if (doubles == 0) {
            when (mode) {
                MODE_STARE -> if (frame < 5) faceMC.gotoAndStop(frame + 1)
                MODE_BLINK -> if (frame < 10) faceMC.gotoAndStop(frame + 1)
                MODE_SHOUT -> {
                    if (frame < 25) {
                        faceMC.gotoAndStop(frame + 1)
                    } else {
                        faceMC.gotoAndStop(10)
                        mode = MODE_BLINK
                        isShouting = false
                        startWalking()
                    }
                }
            }
        }
        if (frame >= 10) {
            bodyRedMC.alpha = bodyRedMC.alpha * 0.9f + 0.1f
        }

        if (gracePeriod <= 0 && !scene.noYellingYet) {
            val opposite = if (peepType == "circle") "square" else "circle"
            val closeTo = touchingPeeps(90f) { !it.offended && it.isWalking && it.peepType == opposite }
            if (isWalking && closeTo.isNotEmpty()) {
                val other = closeTo[0]
                flip = if (other.x > x) 1f else -1f
                bounce = 1.7f
                velY = 0f
                velX = 3f * flip
                mode = MODE_SHOUT
                isWalking = false
                isShouting = true

                val angryNum = scene.world.peeps.count { it.className == "AngryPeep" }
                val vol = when {
                    angryNum < 5 -> 1f
                    angryNum < 10 -> 0.7f
                    angryNum < 15 -> 0.42f
                    else -> 0.27f
                }
                scene.host.sound.playSfx("shout", vol)
                gracePeriod = GameConfig.secToTicks(2.5f)

                if (other is NormalPeep && !other.shocked) {
                    other.velX = flip * 5f
                    other.flip = -flip
                    other.beShocked()
                }
            }
        } else {
            gracePeriod--
        }
    }

    override fun walkAnim() {
        hop += speed / 40f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        val t = hop * GameConfig.TAU
        pivotY = abs(sin(t)) * 15f
        rotation = 0f
        if (lastHop < 0.5f && hop >= 0.5f) bounce = 1.2f
        if (lastHop > 0.9f && hop <= 0.1f) bounce = 1.2f
    }

    override fun watchTV() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        flip = if (tv.x > x) 1f else -1f
        val offset = (abs(x - tv.x) - 60f) / 100f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME
        setTimeout(GameConfig.secToTicks((GameConfig.BEAT * 2f + offset).coerceAtLeast(0.1f))) {
            bounce = 1.6f
            mode = MODE_STARE
            scene.host.sound.playSfx("squeak")
        }
        setTimeout(GameConfig.secToTicks((waitSec + offset).coerceAtLeast(0.2f))) {
            bounce = 1.3f
            mode = MODE_BLINK
        }
        setTimeout(GameConfig.secToTicks((waitSec + 1f + offset).coerceAtLeast(0.3f))) {
            startWalking()
        }
    }
}

class HappyWeirdoPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "HappyWeirdoPeep"
    private val bodyMC = addClip("happy_weirdo", anchorX = 0.35f, anchorY = 1.0f)

    private var mode = -1
    private val MODE_SMILE = 1
    private val MODE_FROWN = 2
    private var doubles = 0
    private var wander = 0f

    init {
        x = 115f
        y = 170f
        hop = 0f
        lastHop = 0.99f
        direction = 1f
        speed = 2f
    }

    fun smile() { mode = MODE_SMILE }
    fun frown() { mode = MODE_FROWN }

    override fun onStartWalking() {
        speed = 2f
    }

    override fun onUpdatePeep() {
        direction += wander
        if (Random.nextFloat() < 0.05f) wander = Random.nextFloat() * 0.1f - 0.05f
        stayWithinRect(100f, 860f, 100f, 480f, 0.15f)

        doubles = (doubles + 1) % 4
        if (doubles == 0) {
            val frame = bodyMC.currentFrame
            when (mode) {
                MODE_SMILE -> if (frame < 2) bodyMC.gotoAndStop(frame + 1)
                MODE_FROWN -> if (frame < 5) bodyMC.gotoAndStop(frame + 1)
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
        if (lastHop > 0.9f && hop <= 0.1f) bounce = 1.2f
    }

    override fun standAnim() {
        hop += speed / 150f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        if (mode != MODE_FROWN) {
            rotation = sin(hop * GameConfig.TAU) * 0.1f
            pivotY = 0f
        }
    }

    fun prepareForMurder() {
        stopWalking()
        x = 540f
        y = 470f
        velX = -1f
        velY = 0f
        flip = -1f
        scene.avoidSpots.add(AvoidSpot(480f, 430f, 150f))
    }
}

class EvilHatPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "EvilHatPeep"
    private val gunMC = addClip("gun")
    private val bodyMC = addClip("hatguy")

    var victim: HappyWeirdoPeep? = null
    var freezeEveryone: (() -> Unit)? = null
    var bang: (() -> Unit)? = null

    private var doubles = 0
    private var mode = 0
    private var isMurdering = false
    var hasGunOut = false

    init {
        gunMC.gotoAndStop(0)
        bodyMC.gotoAndStop(0)
        loopBounds = false
        goThroughSpots = true
        pauseAnimsWhenNotWatching = true
        x = -300f
        y = 470f
        direction = 0f
    }

    override fun onUpdatePeep() {
        if (x > 420f && !isMurdering) {
            itsMurderTime()
        }
        doubles = (doubles + 1) % 3
        if (doubles == 0 && mode == 1 && gunMC.currentFrame < 17) {
            gunMC.gotoAndStop(gunMC.currentFrame + 1)
        }
        if (mode == 0) {
            speed = if (scene.director.isWatchingTV) 0f else 1.25f
        }
    }

    override fun walkAnim() {
        hop += speed / 40f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        val t = hop * GameConfig.TAU
        rotation = sin(t) * 0.2f
        pivotY = abs(sin(t)) * 7f
    }

    private fun itsMurderTime() {
        isMurdering = true
        stopWalking()
        bounce = 1.2f

        setTimeout(GameConfig.secToTicks(0.5f)) {
            victim?.smile()
        }
        setTimeout(GameConfig.secToTicks(2.0f)) {
            hasGunOut = true
            scene.host.sound.stopBgm("bg_park")
            scene.host.sound.playSfx("gun_cock")
            mode = 1
        }
        setTimeout(GameConfig.secToTicks(2.5f)) {
            freezeEveryone?.invoke()
            victim?.frown()
        }
        setTimeout(GameConfig.secToTicks(6.0f)) {
            scene.host.sound.playSfx("gunshot")
            bang?.invoke()
        }
    }
}

class PanicPeep(scene: GameWorldScene) : NormalPeep(scene) {
    override val className: String = "PanicPeep"
    var isLover: Boolean = false
    private var loverMC: MovieClip? = null

    init {
        faceMC.gotoAndStop(12)
        onStartWalking()
    }

    override fun onStartWalking() {
        speed = 3f + Random.nextFloat() * 2f
    }

    fun setLover(type: String) {
        setType(type)
        if (type == "circle") {
            x = 635f
            y = 200f
            direction = GameConfig.TAU * -0.12f
        } else {
            x = 665f
            y = 200f
            direction = GameConfig.TAU * -0.10f
        }
        val mc = addClip("lover_panic")
        mc.gotoAndStop(if (type == "circle") 0 else 1)
        loverMC = mc
        loopBounds = false
        isLover = true
    }

    override fun onUpdatePeep() {
        if (isLover && y < -500f) {
            kill()
        }
    }

    override fun walkAnim() {
        hop += speed / 60f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        val t = hop * GameConfig.TAU
        rotation = sin(t) * 0.3f
        pivotY = abs(sin(t)) * 15f
        if (lastHop < 0.5f && hop >= 0.5f) bounce = 1.2f
        if (lastHop > 0.9f && hop <= 0.1f) bounce = 1.2f
    }

    fun getKilledBy(killer: MurderPeep) {
        val (corpseFrame, corpseVel, goreAmt) = when (killer.weaponType) {
            "gun" -> Triple(0, 2f, 5)
            "bat" -> Triple(1, 5f, 15)
            "shotgun" -> Triple(2, 10f, 30)
            "axe" -> Triple(3, 5f, 15)
            else -> Triple(0, 2f, 5)
        }
        scene.shaker.shake(30f)

        val f = if (killer.x < x) -1f else 1f
        val frameOffset = if (peepType == "circle") 0 else 1
        val body = DeadBody(scene)
        body.initBody(
            dir = -GameConfig.TAU / 4f - f * 0.7f,
            velocity = corpseVel,
            px = x,
            py = y,
            flipDir = f,
            frame = (corpseFrame + 2) * 2 + frameOffset
        )
        scene.world.addProp(body)

        repeat(goreAmt) {
            val g = Gore(scene)
            g.initGore(
                dir = -GameConfig.TAU / 4f - f * Random.nextFloat() * 0.5f,
                velocity = corpseVel + Random.nextFloat() * 7f,
                px = x,
                py = y,
                pz = Random.nextFloat() * -30f
            )
            scene.world.addProp(g)
        }

        val myType = peepType
        kill()

        val replacement = PanicPeep(scene)
        replacement.setType(myType)
        replacement.x = if (Random.nextFloat() < 0.5f) -50f else GameConfig.WIDTH + 50f
        replacement.y = Random.nextFloat() * GameConfig.HEIGHT
        scene.world.addPeep(replacement)
    }
}

class MurderPeep(scene: GameWorldScene) : Peep(scene) {
    override val className: String = "MurderPeep"
    private val bodyMC = addClip("body")
    private val faceMC = addClip("face_murder")
    var weaponType: String = "gun"
    private var weaponMC: MovieClip? = null

    private var mode = 0
    private val MODE_STARE = 0
    private val MODE_CRAZY = 1
    private val MODE_KILL = 2
    private var doubles = 0
    private var gracePeriod = -1
    private var standingTime = -1

    fun initMurderer(shapeType: String, weapon: String) {
        peepType = shapeType
        bodyMC.gotoAndStop(if (shapeType == "circle") 0 else 1)
        weaponType = weapon
        weaponMC = addClip("weapon_$weapon").also { it.gotoAndStop(0) }

        val tv = scene.tv ?: return
        x = tv.x + if (shapeType == "circle") -60f else 60f
        y = tv.y + Random.nextFloat()
        flip = if (shapeType == "circle") 1f else -1f
        gracePeriod = if (shapeType == "circle") 30 else 50
        watchTV()
    }

    override fun onStartWalking() {
        speed = 3f
    }

    override fun onUpdatePeep() {
        doubles = (doubles + 1) % 4
        stayWithinRect(100f, 860f, 100f, 480f, 0.15f)

        if (doubles == 0) {
            val ff = faceMC.currentFrame
            when (mode) {
                MODE_STARE -> faceMC.gotoAndStop(if (ff < 4) ff + 1 else 0)
                MODE_CRAZY, MODE_KILL -> faceMC.gotoAndStop(if (ff < 13) ff + 1 else 9)
            }
            val w = weaponMC
            if (w != null && (mode == MODE_CRAZY || mode == MODE_KILL)) {
                val wf = w.currentFrame
                if (wf < 5) {
                    w.gotoAndStop(wf + 1)
                } else if (wf >= 6) {
                    if (wf < 15) {
                        w.gotoAndStop(wf + 1)
                    } else {
                        if (standingTime <= 0) {
                            startWalking()
                            w.gotoAndStop(5)
                        } else {
                            standingTime--
                        }
                    }
                }
            }
        }

        if (gracePeriod <= 0) {
            val otherType = if (peepType == "circle") "square" else "circle"
            val closeTo = touchingPeeps(120f) { it.className == "PanicPeep" && it.peepType == otherType }
            if (closeTo.isNotEmpty() && isWalking) {
                val victim = closeTo[0] as PanicPeep
                flip = if (victim.x > x) 1f else -1f
                mode = MODE_KILL
                weaponMC?.gotoAndStop(6)
                gracePeriod = GameConfig.secToTicks(GameConfig.BEAT * 2f)
                bounce = 1.6f
                standingTime = 5
                stopWalking()

                val snd = when (weaponType) {
                    "gun" -> "gunshot"
                    "axe", "bat" -> "impact"
                    "shotgun" -> "shotgun"
                    else -> "gunshot"
                }
                scene.host.sound.playSfx(snd, 0.25f)
                victim.getKilledBy(this)
            }
        } else if (isWalking) {
            gracePeriod--
        }
    }

    override fun walkAnim() {
        hop += speed / 40f
        if (hop > 1f) hop -= 1f
        flip = if (velX < 0f) -1f else 1f
        pivotY = abs(sin(hop * GameConfig.TAU)) * 15f
        rotation = (Random.nextFloat() * 2f - 1f) * 0.05f
    }

    override fun standAnim() {
        rotation = (Random.nextFloat() * 2f - 1f) * 0.05f
        pivotY = 0f
    }

    override fun watchTV() {
        clearAnims()
        val tv = scene.tv ?: return
        stopWalking(true)
        flip = if (tv.x > x) 1f else -1f
        val waitSec = Director.ZOOM_OUT_1_TIME + Director.SEE_VIEWERS_TIME
        setTimeout(GameConfig.secToTicks(GameConfig.BEAT * 2f)) {
            bounce = 1.6f
            mode = MODE_CRAZY
        }
        setTimeout(GameConfig.secToTicks(waitSec + 1f)) {
            startWalking()
            direction = if (peepType == "circle") {
                PI.toFloat() + (Random.nextFloat() * 2f - 1f)
            } else {
                Random.nextFloat() * 2f - 1f
            }
        }
    }
}

class HelpingAnim(scene: GameWorldScene) : AnimationProp(scene) {
    override val className: String = "HelpingAnim"
    var hasHelped: Boolean = false
    private var triples = 0
    private var gracePeriod = GameConfig.secToTicks(Director.ZOOM_OUT_2_TIME * 0.8f)
    private var frame2 = 0
    private var loversGone = false
    private val spot: AvoidSpot

    init {
        initClip(180f, 170f, "helping")
        spot = AvoidSpot(x, y - 40f, 170f)
        scene.avoidSpots.add(spot)
        scene.noYellingYet = true
    }

    override fun updateAnimation() {
        if (scene.director.isWatchingTV) {
            gracePeriod = GameConfig.secToTicks(Director.ZOOM_OUT_2_TIME * 0.9f)
        }
        if (gracePeriod > 0) {
            gracePeriod--
            return
        }
        triples = (triples + 1) % 3
        if (triples == 0 && !scene.director.isWatchingTV) {
            var frame = mc.currentFrame
            if (frame < 110) {
                frame++
                mc.gotoAndStop(frame)
                if (frame == 12) scene.host.sound.playSfx("scream")
                if (frame == 70) {
                    hasHelped = true
                    scene.host.sound.playSfx("squeak")
                }
            } else {
                frame2++
                if (frame2 > 20) {
                    mc.gotoAndStop(111)
                    byeLovers()
                }
                if (frame2 > 170) {
                    byeSelf()
                }
            }
        }
    }

    private fun byeLovers() {
        if (loversGone) return
        loversGone = true
        val l1 = LoverPeep(scene).apply {
            x = 188f; y = 165f
            setType("circle")
            hideHat()
            faceMC.gotoAndStop(6)
            bounceVel = 0.22f
            loopBounds = false
            startWalking()
        }
        val l2 = LoverPeep(scene).apply {
            follow(l1)
            x = 235f; y = 165f
            setType("square")
            faceMC.gotoAndStop(6)
            bounceVel = 0.22f
            loopBounds = false
            startWalking()
        }
        scene.world.addPeep(l1)
        scene.world.addPeep(l2)
        scene.avoidSpots.remove(spot)
        scene.noYellingYet = false
    }

    private fun byeSelf() {
        scene.world.addPeep(HappyWeirdoPeep(scene))
        kill()
    }
}

class ProtestAnim(scene: GameWorldScene) : AnimationProp(scene) {
    override val className: String = "ProtestAnim"
    private var stunned = false
    private var triples = 0

    init {
        initClip(650f, 200f, "peace")
        scene.avoidSpots.add(AvoidSpot(640f, 150f, 150f))
    }

    override fun updateAnimation() {
        triples = (triples + 1) % 3
        if (triples == 0) {
            if (!stunned) {
                mc.gotoAndStop(if (mc.currentFrame < 30) mc.currentFrame + 1 else 0)
            } else {
                mc.gotoAndStop(31)
            }
        }
    }

    fun beStunned() {
        stunned = true
    }
}

data class AvoidSpot(val x: Float, val y: Float, val radius: Float)
