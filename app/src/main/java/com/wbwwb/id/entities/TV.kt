package com.wbwwb.id.entities

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.StringsID
import com.wbwwb.id.scenes.GameWorldScene

class TV(scene: GameWorldScene) : Prop(scene) {
    override val className: String = "TV"

    val offsetX = 0f
    val offsetY = -113.5f
    val zoomScale = 8f

    private var photoBitmap: Bitmap? = null
    private var chyronText: String = ""
    private var chyronFail: Boolean = false
    private var chyronNothing: Boolean = false
    private var chyronAlpha: Float = 0f
    private var chyronOffsetX: Float = 0f
    private var textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(scene.host.assets.typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val photoDst = RectF()
    private val chyronDst = RectF()

    init {
        x = GameConfig.WIDTH / 2f
        y = GameConfig.HEIGHT / 2f + 80f
        width = 150f
        height = 180f
    }

    fun placePhoto(photo: Bitmap?, text: String, fail: Boolean, nothing: Boolean) {
        photoBitmap = photo
        chyronText = text
        chyronFail = fail
        chyronNothing = nothing
        chyronAlpha = 0f
        chyronOffsetX = 15f

        scene.host.scheduler.animate(
            seconds = 0.5f,
            easing = GameConfig::easeQuadInOut,
            onStep = { t -> chyronAlpha = t }
        )
        scene.host.scheduler.animate(
            seconds = 0.8f,
            easing = GameConfig::easeQuadInOut,
            onStep = { t -> chyronOffsetX = 15f * (1f - t) }
        )
    }

    override fun render(canvas: Canvas, paint: Paint) {
        val tvBmp = scene.host.assets.getBitmap("tv") ?: return
        val tvW = tvBmp.width * 0.5f
        val tvH = tvBmp.height * 0.5f

        canvas.save()
        canvas.translate(x, y)
        canvas.drawBitmap(
            tvBmp,
            null,
            RectF(-tvW / 2f, -tvH, tvW / 2f, 0f),
            paint
        )

        val screenW = CameraView.WIDTH * 0.5f
        val screenH = CameraView.HEIGHT * 0.5f
        val sx = offsetX - screenW / 2f
        val sy = offsetY - screenH / 2f
        photoDst.set(sx, sy, sx + screenW, sy + screenH)

        val p = photoBitmap
        if (p != null && !p.isRecycled) {
            canvas.save()
            canvas.clipRect(photoDst)
            canvas.drawBitmap(p, null, photoDst, paint)

            if (chyronAlpha > 0.01f) {
                val resKey = when {
                    chyronNothing -> "chyron3"
                    chyronFail -> "chyron2"
                    else -> "chyron"
                }
                val chBmp = scene.host.assets.getBitmap(resKey)
                val prevAlpha = paint.alpha
                paint.alpha = (chyronAlpha * 255f).toInt().coerceIn(0, 255)
                if (chBmp != null) {
                    chyronDst.set(
                        sx + chyronOffsetX * 0.5f,
                        sy,
                        sx + screenW + chyronOffsetX * 0.5f,
                        sy + screenH
                    )
                    canvas.drawBitmap(chBmp, null, chyronDst, paint)
                }
                paint.alpha = prevAlpha

                val cleanText = if (chyronNothing) {
                    StringsID.chyronNothing
                } else {
                    chyronText.replace("*", "")
                }

                // Draw crisp Indonesian breaking-news chyron text centered on the red/black bar
                textPaint.alpha = (chyronAlpha * 255f).toInt().coerceIn(0, 255)
                var fSize = 10.5f
                if (cleanText.length > 28) fSize = 8.2f
                else if (cleanText.length > 22) fSize = 9.2f
                textPaint.textSize = fSize
                val maxW = screenW - 14f
                val measured = textPaint.measureText(cleanText)
                if (measured > maxW && measured > 0f) {
                    textPaint.textSize = (fSize * maxW / measured).coerceAtLeast(5.2f)
                }

                val textX = sx + screenW / 2f + chyronOffsetX * 0.5f
                val textY = sy + screenH * 0.875f + textPaint.textSize * 0.32f
                canvas.drawText(cleanText, textX, textY, textPaint)
            }

            canvas.restore()
        }

        canvas.restore()
    }
}
