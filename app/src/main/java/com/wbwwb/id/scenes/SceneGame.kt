package com.wbwwb.id.scenes

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.GameHost
import com.wbwwb.id.engine.Scene
import com.wbwwb.id.engine.StringsID
import com.wbwwb.id.entities.*
import kotlin.math.PI
import kotlin.random.Random

abstract class GameWorldScene(val host: GameHost) : Scene {
    lateinit var world: World
    lateinit var camera: CameraView
    lateinit var director: Director
    var tv: TV? = null
    lateinit var shaker: ScreenShake
    lateinit var zoomer: ScreenZoomOut
    val avoidSpots = mutableListOf<AvoidSpot>()
    var noYellingYet: Boolean = false

    var sceneScale: Float = 1f
    var sceneX: Float = 0f
    var sceneY: Float = 0f
    var offX: Float = 0f
    var offY: Float = 0f
}

/**
 * Scene permainan utama (Babak I, II, III) dengan seluruh mekanik asli WBWWB.
 */
class SceneGame(host: GameHost) : GameWorldScene(host) {
    private var blackoutAlpha = 1f
    private var manifestoIndex = -1
    private var protestProp: ProtestAnim? = null

    init {
        world = World(this, bgKey = "bg")
        camera = CameraView(this)
        director = Director(this)
        tv = TV(this).also { world.addProp(it) }
        shaker = ScreenShake(this)
        zoomer = ScreenZoomOut(this)

        host.scheduler.animate(
            seconds = GameConfig.BEAT,
            easing = GameConfig::easeQuadInOut,
            onStep = { blackoutAlpha = 1f - it }
        )

        stageStart()
        stageHat()
    }

    override fun update() {
        world.update()
        camera.update()
        director.update()
        zoomer.update()
        shaker.update()
        val ratio = 1f - (zoomer.timer.toFloat() / zoomer.fullTimer.toFloat())
        shaker.baseAlpha = 0.15f + ratio * 0.45f
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.drawColor(Color.BLACK)
        canvas.save()
        canvas.translate(sceneX + offX, sceneY + offY)
        canvas.scale(sceneScale, sceneScale)

        world.render(canvas, paint)
        camera.render(canvas, paint)
        shaker.renderSnow(canvas, paint)
        zoomer.renderLaptop(canvas, paint)

        canvas.restore()

        if (blackoutAlpha > 0.01f) {
            val prev = paint.alpha
            val oldColor = paint.color
            paint.color = Color.BLACK
            paint.alpha = (blackoutAlpha * 255f).toInt().coerceIn(0, 255)
            canvas.drawRect(0f, 0f, GameConfig.WIDTH, GameConfig.HEIGHT, paint)
            paint.color = oldColor
            paint.alpha = prev
        }
    }

    override fun onPointerMove(x: Float, y: Float) {
        camera.moveTo(x, y)
    }

    override fun onPointerDown(x: Float, y: Float) {
        camera.moveTo(x, y)
    }

    override fun onPointerUp(x: Float, y: Float) {
        camera.moveTo(x, y)
        camera.triggerShutter()
    }

    override fun onShutterPressed() {
        camera.triggerShutter()
    }

    override fun onDestroy() {
        camera.release()
        host.sound.stopAllBgm()
    }

    // =========================================================================
    // ACT I
    // =========================================================================

    private fun stageStart() {
        world.clearPeeps()
        world.addBalancedPeeps(20)
    }

    private fun stageHat() {
        val hat = HatPeep(this)
        world.addPeep(hat)

        director.onTakePhoto = { d ->
            val caughtHat = d.getPropsInCamera { it.className == "HatPeep" }.firstOrNull() as? HatPeep
            if (caughtHat != null) {
                d.photoData.audience = 3
                d.photoData.caughtHatPeep = caughtHat
                d.chyron = StringsID.niceHat
            } else {
                chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            val caughtHat = d.photoData.caughtHatPeep
            if (caughtHat != null) {
                world.addBalancedPeeps(1)
                d.audienceCutToTV(doSomethingElse = { it.wearHat() })
                caughtHat.kill()
                stageLovers()
            } else {
                d.audienceCutToTV()
            }
        }
    }

    private fun stageLovers() {
        val lover1 = LoverPeep(this).apply { setType("circle") }
        val lover2 = LoverPeep(this).apply {
            setType("square")
            follow(lover1)
        }
        world.addPeep(lover1)
        world.addPeep(lover2)

        director.onTakePhoto = { d ->
            if (!chyLovers(d) && !chyHats(d)) {
                chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            if (!cutLovers(d) && !cutHats(d)) {
                d.audienceCutToTV()
            }
            stageScreamer()
        }
    }

    // =========================================================================
    // ACT II
    // =========================================================================

    private fun stageScreamer() {
        val crazy = CrazyPeep(this)
        world.addPeep(crazy)

        director.onTakePhoto = { d ->
            val caughtCrazy = d.getPropsInCamera { it.className == "CrazyPeep" }.firstOrNull() as? CrazyPeep
            val shocked = d.getPropsInCamera { it is NormalPeep && it.shocked }.firstOrNull()
            when {
                caughtCrazy != null -> {
                    if (crazy.isScreaming()) {
                        d.photoData.hijack = true
                        d.photoData.audienceCircles = 1
                        d.photoData.audienceSquares = 0
                        d.photoData.caughtCrazy = caughtCrazy
                        d.chyron = StringsID.crazySquareAttacks
                    } else {
                        d.chyron = if (shocked != null) StringsID.justMissed else StringsID.somethingInteresting
                    }
                }
                chyLovers(d) -> Unit
                chyHats(d) -> Unit
                shocked != null -> d.chyron = StringsID.whoIsScreaming
                else -> chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            val c = d.photoData.caughtCrazy
            if (c != null) {
                world.addBalancedPeeps(1)
                d.audienceCutToTV()
                c.kill()
                world.replaceWatcher("circle", NervousPeep(this))
                stageNervous()
            } else if (!cutLovers(d) && !cutHats(d)) {
                d.audienceCutToTV()
            }
        }
    }

    private fun stageNervous() {
        world.peeps.filter { it.className == "LoverPeep" }.toList().forEach { it.kill() }

        director.onTakePhoto = { d ->
            val nervous = d.getPropsInCamera { it.className == "NervousPeep" }.firstOrNull() as? NervousPeep
            val confused = d.getPropsInCamera { it is NormalPeep && it.confused }.firstOrNull()
            when {
                nervous != null -> {
                    if (nervous.isScared()) {
                        if (confused != null) {
                            d.photoData.hijack = true
                            d.photoData.audienceCircles = 0
                            d.photoData.audienceSquares = 1
                            d.photoData.caughtNervous = nervous
                            d.chyron = StringsID.circleFearsSquares
                        } else {
                            d.chyron = StringsID.whoScaresThem
                        }
                    } else {
                        d.chyron = StringsID.somethingInteresting
                    }
                }
                chyHats(d) -> Unit
                else -> chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            val n = d.photoData.caughtNervous
            if (n != null) {
                world.addBalancedPeeps(1)
                d.audienceCutToTV()
                n.kill()
                world.replaceWatcher("square", SnobbyPeep(this))
                stageSnobby()
            } else if (!cutHats(d)) {
                d.audienceCutToTV()
            }
        }
    }

    private fun stageSnobby() {
        director.onTakePhoto = { d ->
            val snobby = d.getPropsInCamera { it.className == "SnobbyPeep" }.firstOrNull() as? SnobbyPeep
            val offended = d.getPropsInCamera { it is NormalPeep && it.offended }.firstOrNull()
            when {
                snobby != null -> {
                    if (snobby.isSmug) {
                        d.photoData.hijack = true
                        d.photoData.audienceCircles = 1
                        d.photoData.audienceSquares = 0
                        d.photoData.caughtSnobby = snobby
                        d.chyron = StringsID.squaresSnubCircles
                    } else {
                        d.chyron = StringsID.somethingInteresting
                    }
                }
                chyHats(d) -> Unit
                else -> chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            val s = d.photoData.caughtSnobby
            if (s != null) {
                world.peeps.filterIsInstance<NormalPeep>().filter { it.wearingHat }
                    .forEach { it.takeOffHat(true) }
                d.audienceCutToTV()
                s.kill()
                val angry = AngryPeep(this, "circle")
                world.replaceWatcher("circle", angry)
                stageAngryEscalation()
            } else if (!cutHats(d)) {
                d.audienceCutToTV()
            }
        }
    }

    private fun stageAngryEscalation() {
        val helping = HelpingAnim(this)
        world.addProp(helping)

        director.onTakePhoto = { d ->
            if (!chyHelping(d) && !chyProtest(d) && !chyAngry(d) && !chyWeirdo(d) && !chyShocked(d)) {
                chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            if (!cutAngry(d)) {
                d.audienceCutToTV()
            }
            val angryCount = world.peeps.count { it.className == "AngryPeep" }
            val denom = (world.peeps.size - 1).coerceAtLeast(1)
            val ratio = angryCount.toFloat() / denom.toFloat()

            if (ratio > 0.5f && protestProp == null) {
                protestProp = ProtestAnim(this).also { world.addProp(it) }
            }
            if (angryCount >= denom || ratio >= 0.99f) {
                stageEvil()
            }
        }
    }

    // =========================================================================
    // ACT III
    // =========================================================================

    private fun stageEvil() {
        val happy = world.peeps.filterIsInstance<HappyWeirdoPeep>().firstOrNull()
            ?: HappyWeirdoPeep(this).also { world.addPeep(it) }
        happy.prepareForMurder()

        val murderer = EvilHatPeep(this)
        murderer.victim = happy
        murderer.freezeEveryone = {
            val freezeList = world.peeps.filter { it.className == "NormalPeep" || it.className == "AngryPeep" }.toList()
            for (old in freezeList) {
                val stunned = NormalPeep(this)
                stunned.setType(old.peepType)
                stunned.velX = old.velX
                stunned.velY = old.velY
                stunned.flip = if (old.x < GameConfig.WIDTH / 2f) 1f else -1f
                stunned.beStunned()
                world.replacePeep(old, stunned)
                stunned.update()
            }
            protestProp?.beStunned()
            host.sound.stopBgm("bg_park")
        }
        murderer.bang = {
            stagePanic()
        }
        world.addPeep(murderer)

        director.onTakePhoto = { d ->
            val caughtEvil = d.getPropsInCamera { it.className == "EvilHatPeep" }.firstOrNull()
            when {
                murderer.hasGunOut -> d.chyron = StringsID.ellipsis
                caughtEvil != null -> d.chyron = StringsID.coolNoMore
                chyProtest(d) -> Unit
                chyAngry(d) -> Unit
                chyWeirdo(d) -> Unit
                chyShocked(d) -> Unit
                else -> chyPeeps(d)
            }
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { it.audienceCutToTV() }
    }

    private fun stagePanic() {
        host.sound.playBgm("bg_panic", loop = true, initialVolume = 0.75f)
        host.sound.playBgm("bg_creepy", loop = true, initialVolume = 0f)
        host.sound.fadeBgm("bg_creepy", 0f, 1f, 5000L)

        camera.noSounds = true
        director.noSounds = true
        shaker.shake(100f)

        avoidSpots.clear()
        avoidSpots.add(AvoidSpot(530f, 430f, 150f))

        val normals = world.peeps.filter { it.className == "NormalPeep" }.toList()
        for (old in normals) {
            val panic = PanicPeep(this)
            panic.setType(old.peepType)
            world.replacePeep(old, panic)
        }

        protestProp?.kill()
        protestProp = null
        world.addPeep(PanicPeep(this).apply { setLover("circle") })
        world.addPeep(PanicPeep(this).apply { setLover("square") })

        val happy = world.peeps.filterIsInstance<HappyWeirdoPeep>().firstOrNull()
        if (happy != null) {
            val body = DeadBody(this)
            body.initBody(-1.4f, 3.5f, happy.x, happy.y, -1f, 0)
            world.addProp(body)
            repeat(30) {
                val g = Gore(this)
                g.initGore(
                    dir = -(GameConfig.TAU / 4f) + Random.nextFloat(),
                    velocity = 10f + Random.nextFloat() * 5f,
                    px = happy.x,
                    py = happy.y,
                    pz = Random.nextFloat() * -30f
                )
                world.addProp(g)
            }
            happy.kill()
        }

        zoomer.onComplete = {
            host.sound.stopBgm("bg_creepy")
            host.sound.stopBgm("bg_panic")
            host.gotoScene("Credits") { SceneCredits(host) }
        }

        val weapons = arrayOf("gun", "bat", "shotgun", "axe")
        var weaponIndex = 0

        director.onTakePhoto = { d ->
            d.chyron = StringsID.beScared
            d.photoData.forceChyron = true
            d.photoData.noChyronSound = true
        }
        director.onMovePhoto = { it.audienceMovePhoto() }
        director.onCutToTV = { d ->
            d.audienceCutToTV()
            val evil = world.peeps.firstOrNull { it.className == "EvilHatPeep" }
            if (evil != null) {
                evil.kill()
                avoidSpots.clear()
            }
            val killers = world.peeps.filter { it.className == "MurderPeep" }.toList()
            killers.forEach { it.kill() }
            if (killers.isNotEmpty() && !zoomer.started) {
                zoomer.start()
            }

            val w1 = weapons[weaponIndex]
            val m1 = MurderPeep(this).also { it.initMurderer("circle", w1) }
            world.addPeep(m1)
            val w2 = weapons[(weaponIndex + 1) % weapons.size]
            val m2 = MurderPeep(this).also { it.initMurderer("square", w2) }
            world.addPeep(m2)
            weaponIndex = (weaponIndex + 1) % weapons.size
        }
    }

    // =========================================================================
    // CHYRON & CUT MODULES
    // =========================================================================

    private fun chyLovers(d: Director): Boolean {
        val lover = d.getPropsInCamera { it.className == "LoverPeep" }.firstOrNull() as? LoverPeep
            ?: return false
        if (lover.isEmbarrassed) {
            d.chyron = StringsID.outtaHere
        } else {
            d.photoData.caughtLovers = true
            d.photoData.forceChyron = true
            d.chyron = StringsID.getARoom
        }
        return true
    }

    private fun chyHats(d: Director): Boolean {
        val hat = d.getPropsInCamera { it.className == "NormalPeep" && (it as NormalPeep).wearingHat }.firstOrNull()
            ?: return false
        d.photoData.audience = 1
        d.photoData.caughtHat = true
        d.chyron = StringsID.notCoolAnymore
        return true
    }

    private fun chyPeeps(d: Director): Boolean {
        if (camera.isOverTV(true)) {
            d.chyron = StringsID.tvOnTv
            return true
        }
        val peeps = d.getPropsInCamera { it.className == "NormalPeep" }
        val crickets = d.getPropsInCamera { it.className == "Cricket" }
        when {
            crickets.isNotEmpty() -> {
                d.photoData.caughtACricket = true
                d.chyron = if (crickets.size == 1) StringsID.cricky else StringsID.tooManyCrickets
            }
            peeps.isNotEmpty() -> {
                d.chyron = if (peeps.size == 1) StringsID.normalPeep else StringsID.normalPeeps
            }
            else -> {
                d.photoData.itsNothing = true
                d.chyron = StringsID.wowNothing
            }
        }
        return true
    }

    private fun cutLovers(d: Director): Boolean {
        if (!d.photoData.caughtLovers) return false
        d.audienceCutToTV()
        world.peeps.filterIsInstance<LoverPeep>().forEach { it.makeEmbarrassed() }
        return true
    }

    private fun cutHats(d: Director): Boolean {
        if (d.photoData.caughtHat) {
            d.audienceCutToTV(
                doSomethingElse = { it.takeOffHat(false) },
                filterAudience = { it.wearingHat }
            )
            return true
        } else {
            val hatPeeps = world.peeps.filterIsInstance<NormalPeep>().filter { it.wearingHat }
            if (hatPeeps.isNotEmpty()) {
                hatPeeps.random().takeOffHat(true)
            }
            return false
        }
    }

    private fun spoutManifesto(): String {
        if (manifestoIndex < StringsID.manifesto.size - 1) manifestoIndex++
        return StringsID.manifesto[manifestoIndex]
    }

    private fun chyHelping(d: Director): Boolean {
        val h = d.getPropsInCamera { it.className == "HelpingAnim" }.firstOrNull() as? HelpingAnim
            ?: return false
        d.chyron = if (h.hasHelped) spoutManifesto() else StringsID.nerdsNow
        return true
    }

    private fun chyProtest(d: Director): Boolean {
        val p = d.getPropsInCamera { it.className == "ProtestAnim" }.firstOrNull() ?: return false
        d.chyron = spoutManifesto()
        return true
    }

    private fun chyWeirdo(d: Director): Boolean {
        val w = d.getPropsInCamera { it.className == "HappyWeirdoPeep" || it.className == "LoverPeep" }.firstOrNull()
            ?: return false
        d.chyron = spoutManifesto()
        return true
    }

    private fun chyShocked(d: Director): Boolean {
        val s = d.getPropsInCamera { it is NormalPeep && it.shocked }.firstOrNull() ?: return false
        d.chyron = StringsID.shockedPeep
        return true
    }

    private fun chyAngry(d: Director): Boolean {
        val angry = d.getPropsInCamera { it.className == "AngryPeep" }
        if (angry.isEmpty()) return false
        val shocked = d.getPropsInCamera { it is NormalPeep && it.shocked }.firstOrNull()
        val circleShout = d.getPropsInCamera { it.className == "AngryPeep" && (it as Peep).peepType == "circle" && it.isShouting }
        val squareShout = d.getPropsInCamera { it.className == "AngryPeep" && (it as Peep).peepType == "square" && it.isShouting }

        if (circleShout.isNotEmpty() || squareShout.isNotEmpty()) {
            d.photoData.audience = 2
            d.photoData.caughtAngry = true
            val currentAngry = world.peeps.count { it.className == "AngryPeep" }
            val ratio = (currentAngry + 4).toFloat() / (world.peeps.size - 1).coerceAtLeast(1).toFloat()
            when {
                ratio >= 1f -> d.chyron = StringsID.everyoneHates
                ratio >= 0.75f -> d.chyron = StringsID.almostEveryoneHates
                circleShout.isEmpty() -> d.chyron = StringsID.squaresHateCircles
                else -> d.chyron = StringsID.circlesHateSquares
            }
        } else {
            d.chyron = if (shocked != null) StringsID.justMissed else StringsID.areTheyYelling
        }
        return true
    }

    private fun cutAngry(d: Director): Boolean {
        if (!d.photoData.caughtAngry) return false
        d.audienceCutToTV()
        val watchingNormals = world.peeps.filter { it.className == "NormalPeep" && it.isWatching }.toList()
        for (p in watchingNormals) {
            val angry = AngryPeep(this, p.peepType)
            world.replacePeep(p, angry)
            angry.watchTV()
        }
        return true
    }
}
