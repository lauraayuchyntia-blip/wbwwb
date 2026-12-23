package com.wbwwb.id.scenes

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.GameHost
import com.wbwwb.id.engine.Scene
import com.wbwwb.id.engine.StringsID
import com.wbwwb.id.entities.*

class SceneCredits(private val host: GameHost) : Scene {
    private val alphas = FloatArray(8) { 0f }
    private var masterAlpha = 1f

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = host.assets.typeface
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }
    private val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 66f
        textAlign = Paint.Align.CENTER
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCCCCC")
        typeface = host.assets.typeface
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    init {
        val s = host.scheduler
        val b = GameConfig.BEAT
        s.after(b * 3f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[0] = it })
        }
        s.after(b * 6.5f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[0] = 1f - it })
        }
        s.after(b * 7.8f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[1] = it })
        }
        s.after(b * 11f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[1] = 1f - it })
        }
        s.after(b * 12.2f) {
            alphas[2] = 1f
        }
        s.after(b * 14f) {
            alphas[2] = 0f; alphas[3] = 1f
        }
        s.after(b * 16f) {
            alphas[3] = 0f; alphas[4] = 1f
        }
        s.after(b * 18f) {
            alphas[4] = 0f; alphas[5] = 1f
        }
        s.after(b * 20f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[5] = 1f - it })
        }
        s.after(b * 21.5f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[6] = it })
        }
        s.after(b * 23f) {
            s.animate(b, GameConfig::easeQuadInOut, onStep = { alphas[7] = it })
        }
        s.after(b * 26.5f) {
            host.sound.playBgm("bg_nighttime", loop = true, initialVolume = 0f)
            host.sound.fadeBgm("bg_nighttime", 0f, 1f, 2000L)
            s.animate(
                seconds = b,
                easing = GameConfig::easeQuadInOut,
                onStep = { masterAlpha = 1f - it },
                onDone = { host.gotoScene("Post_Credits") { ScenePostCredits(host) } }
            )
        }
    }

    override fun update() {}

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.drawColor(Color.BLACK)
        val cx = GameConfig.WIDTH / 2f
        val cy = GameConfig.HEIGHT / 2f

        for (i in 0..7) {
            val a = alphas[i] * masterAlpha
            if (a <= 0.01f) continue
            val bmp = host.assets.getBitmap("credits000${i + 1}")
            if (bmp != null) {
                val prev = paint.alpha
                paint.alpha = (a * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(bmp, 0f, 0f, paint)
                paint.alpha = prev
            }
            val ai = (a * 255f).toInt().coerceIn(0, 255)
            titlePaint.alpha = ai
            bigPaint.alpha = ai
            subPaint.alpha = ai

            when (i) {
                0 -> {
                    canvas.drawText(StringsID.createdBy, cx, cy - 35f, titlePaint)
                    canvas.drawText(StringsID.nickyCase, cx, cy + 32f, bigPaint)
                }
                1 -> {
                    canvas.drawText(StringsID.manyThanks, cx, 110f, titlePaint)
                }
                2, 3, 4, 5 -> {
                    canvas.drawText(StringsID.patreonSupporters, cx, 78f, titlePaint)
                }
                6 -> {
                    canvas.drawText(StringsID.lastButNotLeast, cx, cy - 42f, titlePaint)
                }
                7 -> {
                    canvas.drawText(StringsID.thankYouForPlaying, cx, cy + 28f, bigPaint)
                    canvas.drawText(StringsID.fanTranslateNote, cx, cy + 84f, subPaint)
                }
            }
        }
    }

    override fun onPointerUp(x: Float, y: Float) {
        // Tap to skip credits straight to peaceful ending
        host.sound.stopBgm("bg_nighttime")
        host.sound.playBgm("bg_nighttime", loop = true, initialVolume = 0f)
        host.sound.fadeBgm("bg_nighttime", 0f, 1f, 1500L)
        host.gotoScene("Post_Credits") { ScenePostCredits(host) }
    }
}

class ScenePostCredits(host: GameHost) : GameWorldScene(host) {
    private var blackoutAlpha = 1f
    private var streamBmp: Bitmap? = null
    private val streamDst = RectF()

    init {
        world = World(this, bgKey = "bg_dark").apply { drawShadeOverlay = true }
        director = Director(this)
        shaker = ScreenShake(this)
        zoomer = ScreenZoomOut(this)
        camera = CameraView(
            scene = this,
            noIntro = true,
            streaming = true,
            onTakePhotoCallback = {
                host.sound.stopBgm("bg_nighttime")
                host.gotoScene("Post_Post_Credits") { ScenePostPostCredits(host) }
            }
        )
        camera.x = GameConfig.WIDTH
        camera.y = GameConfig.HEIGHT

        val candles = listOf(
            468.6f to 276.6f, 535.7f to 281.6f, 679.7f to 279.1f, 612f to 281.6f,
            490.1f to 314.1f, 421.8f to 309f, 363.1f to 301.1f, 786.9f to 304.4f,
            726.1f to 310.5f, 656.9f to 309.5f, 869.8f to 350.3f, 820f to 373.5f,
            768.2f to 382.8f, 698.4f to 389f, 464.6f to 386.1f, 396.3f to 382.3f,
            339.6f to 370.1f, 294.3f to 350.3f
        )
        for ((cx, cy) in candles) {
            world.addBg(Candlelight(this, cx, cy))
        }
        world.addProp(LoversWatching(this, "circle"))
        world.addProp(LoversWatching(this, "square"))

        val crickets = listOf(400f to 353f, 420f to 370f, 450f to 380f)
        for ((cx, cy) in crickets) {
            val c = Cricket(this).apply {
                x = cx
                y = cy
                mc.gotoAndStop(1)
            }
            world.addProp(c)
        }

        host.scheduler.animate(
            seconds = GameConfig.BEAT,
            easing = GameConfig::easeQuadInOut,
            onStep = { blackoutAlpha = 1f - it }
        )
    }

    override fun update() {
        world.update()
        camera.update()
        streamBmp = camera.captureWorldTexture()
    }

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.drawColor(Color.BLACK)
        world.render(canvas, paint)

        val sb = streamBmp
        if (sb != null && !sb.isRecycled) {
            val sw = GameConfig.WIDTH / 8f
            val sh = GameConfig.HEIGHT / 8f
            val sx = GameConfig.WIDTH / 2f - sw / 2f - 2f
            val sy = GameConfig.HEIGHT / 2f - sh / 2f + 2f
            streamDst.set(sx, sy, sx + sw, sy + sh)
            canvas.drawBitmap(sb, null, streamDst, paint)
        }

        camera.render(canvas, paint)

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

    override fun onPointerMove(x: Float, y: Float) { camera.moveTo(x, y) }
    override fun onPointerDown(x: Float, y: Float) { camera.moveTo(x, y) }
    override fun onPointerUp(x: Float, y: Float) {
        camera.moveTo(x, y)
        camera.triggerShutter()
    }
    override fun onShutterPressed() { camera.triggerShutter() }
    override fun onDestroy() {
        camera.release()
    }
}

class ScenePostPostCredits(private val host: GameHost) : Scene {
    override val unpauseable: Boolean = true
    private var visible = false
    private var pressedIndex = -1

    private data class EndButton(val cx: Float, val cy: Float, val label: String, val onClick: () -> Unit)
    private val buttons = listOf(
        EndButton(245f, 325f, StringsID.otherWorkButton) { host.onOpenUrl("https://ncase.me/") },
        EndButton(480f, 325f, StringsID.originalPageButton) { host.onOpenUrl("https://ncase.itch.io/wbwwb") },
        EndButton(715f, 325f, StringsID.replayButton) {
            host.sound.stopAllBgm()
            host.gotoScene("Quote") { SceneQuote(host) }
        }
    )

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 44f
        textAlign = Paint.Align.CENTER
    }
    private val btnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 19f
        textAlign = Paint.Align.CENTER
    }
    private val shareTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCCCCC")
        typeface = host.assets.typeface
        textSize = 20f
        textAlign = Paint.Align.CENTER
    }
    private val btnBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rectF = RectF()

    init {
        host.scheduler.after(GameConfig.BEAT * 1.2f) { visible = true }
    }

    override fun update() {}

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.drawColor(Color.BLACK)
        if (!visible) return

        val cx = GameConfig.WIDTH / 2f
        canvas.drawText(StringsID.WBWWB, cx, 195f, titlePaint)
        canvas.drawText(StringsID.fanTranslateNote, cx, 232f, shareTextPaint)

        buttons.forEachIndexed { idx, b ->
            btnBgPaint.color = if (idx == pressedIndex) Color.parseColor("#E04F3E") else Color.parseColor("#242424")
            rectF.set(b.cx - 105f, b.cy - 28f, b.cx + 105f, b.cy + 28f)
            canvas.drawRoundRect(rectF, 10f, 10f, btnBgPaint)
            canvas.drawText(b.label, b.cx, b.cy + 7f, btnTextPaint)
        }

        canvas.drawText(StringsID.shareThePain, cx, 405f, shareTextPaint)
        btnBgPaint.color = if (pressedIndex == 99) Color.parseColor("#E04F3E") else Color.parseColor("#333333")
        rectF.set(cx - 100f, 422f, cx + 100f, 466f)
        canvas.drawRoundRect(rectF, 10f, 10f, btnBgPaint)
        canvas.drawText("BAGIKAN", cx, 451f, btnTextPaint)
    }

    private fun hitButton(x: Float, y: Float): Int {
        buttons.forEachIndexed { idx, b ->
            if (x in (b.cx - 105f)..(b.cx + 105f) && y in (b.cy - 28f)..(b.cy + 28f)) return idx
        }
        val cx = GameConfig.WIDTH / 2f
        if (x in (cx - 100f)..(cx + 100f) && y in 422f..466f) return 99
        return -1
    }

    override fun onPointerDown(x: Float, y: Float) {
        if (!visible) return
        pressedIndex = hitButton(x, y)
    }

    override fun onPointerUp(x: Float, y: Float) {
        if (!visible) return
        val hit = hitButton(x, y)
        pressedIndex = -1
        if (hit in buttons.indices) {
            host.sound.playSfx("squeak")
            buttons[hit].onClick()
        } else if (hit == 99) {
            host.sound.playSfx("squeak")
            host.onShareText(StringsID.shareMessage)
        }
    }
}
