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

class ScenePreloader(private val host: GameHost) : Scene {
    override val unpauseable: Boolean = true

    private val barClip = host.assets.makeMovieClip("preload_play", 0.5f, 0.5f)
    private var barScale = 1.0f
    private var barEase = 0.9f
    private var loaded = false
    private var progress = 0f
    private var hoveringPlay = false
    private val barX = 278f
    private val barY = 250f

    private val streamBmp = Bitmap.createBitmap(
        GameConfig.WIDTH.toInt(),
        GameConfig.HEIGHT.toInt(),
        Bitmap.Config.ARGB_8888
    )
    private val streamCanvas = Canvas(streamBmp)
    private val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val loadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4C4C4C")
        typeface = host.assets.typeface
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }
    private val playTimePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val warningPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#888888")
        typeface = host.assets.typeface
        textSize = 20f
        textAlign = Paint.Align.CENTER
    }
    private val playBtnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#111111")
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 36f
        textAlign = Paint.Align.CENTER
    }
    private val rectF = RectF()
    private var renderRecursiveGuard = false

    init {
        barClip.gotoAndStop(0)
        host.assets.loadMainAssetsAsync(
            soundEngine = host.sound,
            onProgress = { ratio -> progress = ratio },
            onComplete = {
                loaded = true
                barClip.gotoAndStop(1)
                barScale = 1.1f
            }
        )
    }

    override fun update() {
        val target = if (hoveringPlay) 1.05f else 1.0f
        barScale = barScale * barEase + target * (1f - barEase)
    }

    override fun render(canvas: Canvas, paint: Paint) {
        drawCore(canvas, paint, includeStream = true)
        if (!renderRecursiveGuard) {
            renderRecursiveGuard = true
            streamBmp.eraseColor(Color.BLACK)
            drawCore(streamCanvas, tempPaint, includeStream = false)
            renderRecursiveGuard = false
        }
    }

    private fun drawCore(canvas: Canvas, paint: Paint, includeStream: Boolean) {
        canvas.drawColor(Color.BLACK)
        host.assets.getBitmap("bg_preload")?.let { canvas.drawBitmap(it, 0f, 0f, paint) }

        if (includeStream) {
            canvas.save()
            canvas.translate(722f, 359f)
            canvas.rotate(5.0f)
            canvas.scale(0.29f, 0.29f)
            canvas.drawBitmap(
                streamBmp,
                -GameConfig.WIDTH / 2f,
                -GameConfig.HEIGHT / 2f,
                paint
            )
            canvas.restore()
        }

        host.assets.getBitmap("bg_preload_2")?.let { canvas.drawBitmap(it, 0f, 0f, paint) }

        // Play / Loading button
        canvas.save()
        canvas.translate(barX, barY)
        canvas.scale(barScale, barScale)
        if (!loaded) {
            barClip.gotoAndStop(0)
            barClip.draw(canvas, paint)
            val pct = (progress * 100f).toInt().coerceIn(0, 100)
            canvas.drawText("${StringsID.loadingPrefix} $pct%", 0f, 8f, loadingPaint)
        } else {
            // Crisp native rounded button so Indonesian "MAIN" fits cleanly
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (hoveringPlay) Color.parseColor("#FFD24C") else Color.WHITE
            }
            rectF.set(-115f, -40f, 115f, 40f)
            canvas.drawRoundRect(rectF, 12f, 12f, bgPaint)
            canvas.drawText(StringsID.playButton, 0f, 13f, playBtnTextPaint)
        }
        canvas.restore()

        // Playing time & Warning in Indonesian
        canvas.drawText(StringsID.playingTime, barX, 340f, playTimePaint)

        val lines = StringsID.warning.split("\n")
        var ly = 398f
        for (line in lines) {
            canvas.drawText(line, barX, ly, warningPaint)
            ly += 25f
        }
    }

    private fun isInsidePlay(x: Float, y: Float): Boolean {
        return x in (barX - 135f)..(barX + 135f) && y in (barY - 55f)..(barY + 55f)
    }

    override fun onPointerMove(x: Float, y: Float) {
        hoveringPlay = loaded && isInsidePlay(x, y)
    }

    override fun onPointerDown(x: Float, y: Float) {
        if (loaded && isInsidePlay(x, y)) {
            hoveringPlay = true
            barEase = 0.5f
        }
    }

    override fun onPointerUp(x: Float, y: Float) {
        if (loaded && isInsidePlay(x, y)) {
            startGame()
        }
        hoveringPlay = false
    }

    override fun onShutterPressed() {
        if (loaded) startGame()
    }

    private fun startGame() {
        loaded = false
        host.sound.playSfx("squeak")
        host.scheduler.after(0.2f) {
            host.gotoScene("Quote") { SceneQuote(host) }
        }
    }

    override fun onDestroy() {
        if (!streamBmp.isRecycled) streamBmp.recycle()
    }
}

class SceneQuote(private val host: GameHost) : Scene {
    private var q2Alpha = 0f
    private var q3Alpha = 0f
    private var q4Alpha = 0f
    private var allAlpha = 1f

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 46f
        textAlign = Paint.Align.CENTER
    }
    private val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E6E6E6")
        typeface = host.assets.typeface
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCCCCC")
        typeface = Typeface.create(host.assets.typeface, Typeface.BOLD)
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    private val misPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#888888")
        typeface = Typeface.create(host.assets.typeface, Typeface.ITALIC)
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    init {
        val s = host.scheduler
        s.after(GameConfig.BEAT * 1.2f) {
            s.animate(GameConfig.BEAT, GameConfig::easeQuadInOut, onStep = { q2Alpha = it })
        }
        s.after(GameConfig.BEAT * 4.5f) {
            s.animate(GameConfig.BEAT, GameConfig::easeQuadInOut, onStep = { q3Alpha = it })
        }
        s.after(GameConfig.BEAT * 5.8f) {
            s.animate(GameConfig.BEAT, GameConfig::easeQuadInOut, onStep = { q4Alpha = it })
            host.sound.playBgm("bg_park", loop = true, initialVolume = 0f)
            host.sound.fadeBgm("bg_park", 0f, 1f, 2000L)
        }
        s.after(GameConfig.BEAT * 8.0f) {
            s.animate(
                seconds = GameConfig.BEAT,
                easing = GameConfig::easeQuadInOut,
                onStep = { allAlpha = 1f - it },
                onDone = { host.gotoScene("Game") { SceneGame(host) } }
            )
        }
    }

    override fun update() {}

    override fun render(canvas: Canvas, paint: Paint) {
        canvas.drawColor(Color.BLACK)
        val cx = GameConfig.WIDTH / 2f
        val cy = GameConfig.HEIGHT / 2f

        titlePaint.alpha = (q2Alpha * allAlpha * 255f).toInt().coerceIn(0, 255)
        quotePaint.alpha = (q2Alpha * allAlpha * 255f).toInt().coerceIn(0, 255)
        namePaint.alpha = (q3Alpha * allAlpha * 255f).toInt().coerceIn(0, 255)
        misPaint.alpha = (q4Alpha * allAlpha * 255f).toInt().coerceIn(0, 255)

        canvas.drawText(StringsID.WBWWB, cx, cy - 48f, titlePaint)
        canvas.drawText(StringsID.WSOTATOTSU, cx, cy + 12f, quotePaint)
        canvas.drawText(StringsID.MarshallMcLuhan, cx, cy + 76f, namePaint)
        canvas.drawText(StringsID.misattributed, cx, cy + 122f, misPaint)
    }

    override fun onPointerUp(x: Float, y: Float) {
        // Allow quick tap to skip quote smoothly
        host.sound.stopBgm("bg_park")
        host.sound.playBgm("bg_park", loop = true, initialVolume = 0f)
        host.sound.fadeBgm("bg_park", 0f, 1f, 1500L)
        host.gotoScene("Game") { SceneGame(host) }
    }
}
