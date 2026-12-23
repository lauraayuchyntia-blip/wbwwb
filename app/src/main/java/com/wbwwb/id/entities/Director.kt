package com.wbwwb.id.entities

import android.graphics.Bitmap
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.max
import kotlin.math.min

class PhotoData {
    var audience: Int = 0
    var audienceCircles: Int = 0
    var audienceSquares: Int = 0
    var hijack: Boolean = false
    var forceChyron: Boolean = false
    var noChyronSound: Boolean = false
    var itsNothing: Boolean = false
    var caughtACricket: Boolean = false

    var caughtHatPeep: HatPeep? = null
    var caughtHat: Boolean = false
    var caughtLovers: Boolean = false
    var caughtCrazy: CrazyPeep? = null
    var caughtNervous: NervousPeep? = null
    var caughtSnobby: SnobbyPeep? = null
    var caughtAngry: Boolean = false
    var caughtAngryCircle: Boolean = false
    var caughtAngrySquare: Boolean = false
}

class Director(val scene: GameWorldScene) {
    companion object {
        const val ZOOM_OUT_1_TIME = 2.0f
        const val SEE_VIEWERS_TIME = 2.0f
        const val ZOOM_OUT_2_TIME = 2.0f
    }

    var photoData: PhotoData = PhotoData()
    var photoBitmap: Bitmap? = null
    var chyron: String = ""
    var isWatchingTV: Boolean = false
    var noSounds: Boolean = false

    var onTakePhoto: ((Director) -> Unit)? = null
    var onMovePhoto: ((Director) -> Unit)? = null
    var onCutToTV: ((Director) -> Unit)? = null

    private var viewportUpdate: (() -> Unit)? = null

    fun takePhoto(camera: CameraView) {
        photoBitmap = camera.photoBitmap
        val s = scene.host.scheduler

        val t1 = 0.25f
        val t2 = t1 + GameConfig.BEAT
        val t3 = t2 + GameConfig.BEAT * 1.5f
        val t4 = t3 + GameConfig.BEAT * 2f + GameConfig.BEAT * 1.5f
        val t5 = t4 + GameConfig.BEAT * 2f

        s.after(t1) { animMovePhoto() }
        s.after(t2) { animCutToTV() }
        s.after(t3) { animZoomOut1() }
        s.after(t4) { animZoomOut2() }
        s.after(t5) { animReset() }

        chyron = ""
        photoData = PhotoData()
        onTakePhoto?.invoke(this)
    }

    fun audienceMovePhoto() {
        if (noSounds) return
        val d = photoData
        if (!d.noChyronSound && (d.audience > 0 || d.audienceCircles > 0 || d.audienceSquares > 0 || d.forceChyron)) {
            scene.host.sound.playSfx("breaking_news")
        }
    }

    fun audienceCutToTV(
        doSomethingElse: ((NormalPeep) -> Unit)? = null,
        filterAudience: ((NormalPeep) -> Boolean)? = null
    ): Boolean {
        val d = photoData
        var circlesLeft = d.audience
        var squaresLeft = d.audience
        if (d.hijack) {
            circlesLeft = d.audienceCircles
            squaresLeft = d.audienceSquares
            d.audience = d.audienceCircles + d.audienceSquares
        } else {
            d.audienceCircles = d.audience
            d.audienceSquares = d.audience
        }

        val peeps = scene.world.peeps.toList()
        for (p in peeps) {
            if (p.className == "NormalPeep") p.getOuttaTV()
        }

        val tv = scene.tv ?: return false
        if (d.audience > 0) {
            val candidates = peeps.filterIsInstance<NormalPeep>()
                .filter { it.className == "NormalPeep" && (filterAudience == null || filterAudience(it)) }
                .shuffled()

            for (p in candidates) {
                var flip = 1f
                var offset = 0f
                var watch = false
                if (p.peepType == "circle" && circlesLeft > 0) {
                    flip = 1f
                    offset = 60f + (d.audienceCircles - circlesLeft) * 40f
                    watch = true
                    circlesLeft--
                } else if (p.peepType == "square" && squaresLeft > 0) {
                    flip = -1f
                    offset = 60f + (d.audienceSquares - squaresLeft) * 40f
                    watch = true
                    squaresLeft--
                }
                if (watch) {
                    p.x = tv.x - flip * offset
                    p.y = tv.y + Math.random().toFloat()
                    if (doSomethingElse != null) doSomethingElse(p) else p.watchTV()
                }
            }
        }
        return d.audience > 0
    }

    fun getPropsInCamera(filter: ((Prop) -> Boolean)? = null): List<Prop> {
        val cam = scene.camera
        val cl = cam.x - CameraView.WIDTH / 2f
        val cr = cam.x + CameraView.WIDTH / 2f
        val ct = cam.y - CameraView.HEIGHT / 2f
        val cb = cam.y + CameraView.HEIGHT / 2f

        val caught = mutableListOf<Prop>()
        for (prop in scene.world.props) {
            if (prop.dead) continue
            val realY = prop.y + (prop.z ?: 0f)
            val pl = prop.x - prop.width / 2f
            val pr = prop.x + prop.width / 2f
            val pt = realY - prop.height
            val pb = realY
            val totalArea = (prop.width * prop.height).coerceAtLeast(1f)

            if (pr < cl || pl > cr || pb < ct || pt > cb) continue
            val l = max(cl, pl)
            val t = max(ct, pt)
            val r = min(cr, pr)
            val b = min(cb, pb)
            val overlap = (r - l) * (b - t)
            if (overlap / totalArea > 0.33f) {
                if (filter == null || filter(prop)) caught.add(prop)
            }
        }
        return caught
    }

    private fun animMovePhoto() {
        val cam = scene.camera
        val startX = cam.x
        val startY = cam.y
        val targetScale = GameConfig.WIDTH / CameraView.WIDTH
        scene.host.scheduler.animate(
            seconds = GameConfig.BEAT,
            easing = GameConfig::easeCircInOut,
            onStep = { t ->
                cam.drawX = startX + (GameConfig.WIDTH / 2f - startX) * t
                cam.drawY = startY + (GameConfig.HEIGHT / 2f - startY) * t
                cam.drawScale = 1f + (targetScale - 1f) * t
            }
        )
        onMovePhoto?.invoke(this)
    }

    private fun animCutToTV() {
        isWatchingTV = true
        scene.camera.hide()

        val d = photoData
        var fail = false
        val nothing = d.itsNothing
        if (!d.forceChyron && d.audience == 0 && d.audienceCircles == 0 && d.audienceSquares == 0) {
            if (!noSounds) scene.host.sound.playSfx("crickets")
            fail = true

            val c1 = Cricket(scene).also { it.watchTV() }
            scene.world.addProp(c1)

            if (d.caughtACricket) {
                val c2 = Cricket(scene).also {
                    it.watchTV()
                    it.x += 30f
                    it.hopAwayTimeout += 15
                }
                val c3 = Cricket(scene).also {
                    it.watchTV()
                    it.x += 60f
                    it.hopAwayTimeout += 30
                }
                scene.world.addProp(c2)
                scene.world.addProp(c3)
            }
        }

        val tv = scene.tv ?: return
        tv.placePhoto(photoBitmap, chyron, fail, nothing)
        cutViewportTo(tv.x + tv.offsetX, tv.y + tv.offsetY, tv.zoomScale)

        for (p in scene.world.peeps.toList()) {
            if (p.className == "NormalPeep") p.getOuttaTV()
        }
    }

    private fun animZoomOut1() {
        val tv = scene.tv ?: return
        val tx = (tv.x * 3f + GameConfig.WIDTH / 2f) / 4f
        val ty = tv.y + tv.offsetY * 3f / 4f
        tweenViewportTo(tx, ty, 2.5f, GameConfig.BEAT * 2f)
        onCutToTV?.invoke(this)
    }

    private fun animZoomOut2() {
        isWatchingTV = false
        tweenViewportTo(GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f, 1f, GameConfig.BEAT * 2f)
    }

    private fun animReset() {
        scene.camera.reset()
        cutViewportTo(GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f, 1f)
    }

    fun cutViewportTo(vx: Float, vy: Float, vs: Float) {
        scene.world.pivotX = vx
        scene.world.pivotY = vy
        scene.world.scale = vs
    }

    fun tweenViewportTo(vx: Float, vy: Float, vs: Float, durationSec: Float) {
        val w = scene.world
        val sl = w.pivotX - (GameConfig.WIDTH / 2f) / w.scale
        val sr = w.pivotX + (GameConfig.WIDTH / 2f) / w.scale
        val st = w.pivotY - (GameConfig.HEIGHT / 2f) / w.scale
        val sb = w.pivotY + (GameConfig.HEIGHT / 2f) / w.scale

        val el = vx - (GameConfig.WIDTH / 2f) / vs
        val er = vx + (GameConfig.WIDTH / 2f) / vs
        val et = vy - (GameConfig.HEIGHT / 2f) / vs
        val eb = vy + (GameConfig.HEIGHT / 2f) / vs

        scene.host.scheduler.animate(
            seconds = durationSec,
            easing = GameConfig::easeCubicInOut,
            onStep = { rawT ->
                val t = rawT * rawT
                val pl = sl + (el - sl) * t
                val pt = st + (et - st) * t
                val pr = sr + (er - sr) * t
                val pb = sb + (eb - sb) * t
                w.pivotX = (pl + pr) / 2f
                w.pivotY = (pt + pb) / 2f
                w.scale = GameConfig.WIDTH / (pr - pl).coerceAtLeast(1f)
            },
            onDone = { viewportUpdate = null }
        )
    }

    fun update() {
        viewportUpdate?.invoke()
    }
}
