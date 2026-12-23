package com.wbwwb.id.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF

class SpriteAtlas(
    val name: String,
    val bitmap: Bitmap,
    val frames: List<Rect>,
    val frameWidth: Int,
    val frameHeight: Int
) {
    val totalFrames: Int get() = frames.size

    fun drawFrame(
        canvas: Canvas,
        paint: Paint,
        frameIndex: Int,
        dst: RectF
    ) {
        if (frames.isEmpty()) return
        val idx = frameIndex.coerceIn(0, frames.size - 1)
        canvas.drawBitmap(bitmap, frames[idx], dst, paint)
    }
}

class MovieClip(
    val atlas: SpriteAtlas,
    var anchorX: Float = 0.5f,
    var anchorY: Float = 1.0f,
    var scaleX: Float = 1.0f,
    var scaleY: Float = 1.0f,
    var alpha: Float = 1.0f,
    var visible: Boolean = true
) {
    var currentFrame: Int = 0
    val totalFrames: Int get() = atlas.totalFrames
    private val dst = RectF()

    fun gotoAndStop(frame: Int) {
        currentFrame = frame.coerceIn(0, (atlas.totalFrames - 1).coerceAtLeast(0))
    }

    fun draw(canvas: Canvas, paint: Paint) {
        if (!visible || alpha <= 0.005f || atlas.frames.isEmpty()) return
        val rect = atlas.frames[currentFrame.coerceIn(0, atlas.frames.size - 1)]
        val w = rect.width().toFloat()
        val h = rect.height().toFloat()
        val left = -w * anchorX
        val top = -h * anchorY
        dst.set(left, top, left + w, top + h)

        val prevAlpha = paint.alpha
        paint.alpha = (prevAlpha * alpha).toInt().coerceIn(0, 255)

        canvas.save()
        canvas.scale(scaleX, scaleY)
        canvas.drawBitmap(atlas.bitmap, rect, dst, paint)
        canvas.restore()

        paint.alpha = prevAlpha
    }
}
