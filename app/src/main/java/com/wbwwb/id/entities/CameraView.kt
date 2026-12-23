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

class CameraView(
    val scene: GameWorldScene,
    private val noIntro: Boolean = false,
    private val streaming: Boolean = false,
    private val onTakePhotoCallback: (() -> Unit)? = null
) {
    companion object {
        const val WIDTH = GameConfig.WIDTH / 4f   // 240f
        const val HEIGHT = GameConfig.HEIGHT / 4f // 135f
    }

    var x: Float = GameConfig.WIDTH / 2f
    var y: Float = GameConfig.HEIGHT / 2f
    var drawX: Float = x
    var drawY: Float = y
    var drawScale: Float = 1f
    var visible: Boolean = true
    var frozen: Boolean = false
    var noSounds: Boolean = false

    private var flashAlpha = 0f
    private var instructionsAlpha = 0f
    private var instructionsDismissed = false
    var photoBitmap: Bitmap? = null
        private set

    // Reusable snapshot buffer for fast 60fps capture without GC churn
    private val captureWidth = WIDTH.toInt()
    private val captureHeight = HEIGHT.toInt()
    private val snapshotA = Bitmap.createBitmap(captureWidth, captureHeight, Bitmap.Config.ARGB_8888)
    private val snapshotB = Bitmap.createBitmap(captureWidth, captureHeight, Bitmap.Config.ARGB_8888)
    private var useA = true
    private val snapCanvas = Canvas()
    private val snapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val instrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 15, 15, 15)
    }
    private val instrTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(scene.host.assets.typeface, Typeface.BOLD)
        textSize = 16f
        textAlign = Paint.Align.CENTER
    }
    private val rectF = RectF()

    init {
        if (!noIntro) {
            scene.host.scheduler.after(GameConfig.BEAT) {
                if (!instructionsDismissed) {
                    scene.host.scheduler.animate(
                        seconds = GameConfig.BEAT * 0.5f,
                        onStep = { t -> if (!instructionsDismissed) instructionsAlpha = t }
                    )
                }
            }
        }
    }

    fun moveTo(nx: Float, ny: Float) {
        if (frozen) return
        x = nx
        y = ny
        clampPosition()
    }

    fun moveBy(dx: Float, dy: Float) {
        if (frozen) return
        x += dx
        y += dy
        clampPosition()
    }

    fun triggerShutter() {
        if (frozen) return
        if (!streaming) frozen = true
        takePhoto()
        if (!streaming) {
            scene.director.takePhoto(this)
        }
        if (!noSounds) {
            scene.host.sound.playSfx("cam_snap")
        }
    }

    fun takePhoto() {
        if (!streaming) {
            clampPosition()
            photoBitmap = captureWorldTexture()
        }
        flashAlpha = 1f
        scene.host.scheduler.animate(
            seconds = 0.25f,
            onStep = { t -> flashAlpha = 1f - t }
        )
        if (!noIntro && !instructionsDismissed) {
            instructionsDismissed = true
            val start = instructionsAlpha
            scene.host.scheduler.animate(
                seconds = GameConfig.BEAT * 0.25f,
                onStep = { t -> instructionsAlpha = start * (1f - t) }
            )
        }
        onTakePhotoCallback?.invoke()
    }

    fun captureWorldTexture(): Bitmap {
        val target = if (useA) snapshotA else snapshotB
        useA = !useA
        target.eraseColor(Color.BLACK)
        snapCanvas.setBitmap(target)
        snapCanvas.save()
        val sx = x - WIDTH / 2f
        val sy = y - HEIGHT / 2f
        snapCanvas.translate(-sx, -sy)
        scene.world.renderWorldSpace(snapCanvas, snapPaint)
        snapCanvas.restore()
        return target
    }

    fun hide() {
        visible = false
        photoBitmap = null
    }

    fun reset() {
        drawScale = 1f
        drawX = x
        drawY = y
        visible = true
        frozen = false
        clampPosition()
    }

    fun clampPosition() {
        if (x < WIDTH / 2f) x = WIDTH / 2f
        if (x > GameConfig.WIDTH - WIDTH / 2f) x = GameConfig.WIDTH - WIDTH / 2f
        if (y < HEIGHT / 2f) y = HEIGHT / 2f
        if (y > GameConfig.HEIGHT - HEIGHT / 2f) y = GameConfig.HEIGHT - HEIGHT / 2f
    }

    fun update() {
        if (!frozen) {
            clampPosition()
            drawX = x
            drawY = y
        }
    }

    fun isOverTV(smaller: Boolean = false): Boolean {
        val cx = GameConfig.WIDTH / 2f
        val cy = GameConfig.HEIGHT / 2f
        val w = if (smaller) 140f else WIDTH
        val h = if (smaller) 90f else HEIGHT
        return (x > cx - w / 2f && x < cx + w / 2f && y > cy - h / 2f && y < cy + h / 2f)
    }

    fun render(canvas: Canvas, paint: Paint) {
        if (!visible) return
        canvas.save()
        canvas.translate(drawX, drawY)
        canvas.scale(drawScale, drawScale)

        // Captured photo preview during zoom animation
        val p = photoBitmap
        if (!streaming && p != null && !p.isRecycled && frozen) {
            rectF.set(-WIDTH / 2f, -HEIGHT / 2f, WIDTH / 2f, HEIGHT / 2f)
            canvas.drawBitmap(p, null, rectF, paint)
        }

        // Flash overlay
        val flashBmp = scene.host.assets.getBitmap("cam_flash")
        if (flashAlpha > 0.01f && flashBmp != null) {
            val prev = paint.alpha
            paint.alpha = (flashAlpha * 255f).toInt().coerceIn(0, 255)
            val fw = flashBmp.width * 0.5f
            val fh = flashBmp.height * 0.5f
            rectF.set(-fw / 2f, -fh / 2f, fw / 2f, fh / 2f)
            canvas.drawBitmap(flashBmp, null, rectF, paint)
            paint.alpha = prev
        }

        // Camera frame overlay
        val frameBmp = scene.host.assets.getBitmap("cam_frame")
        if (frameBmp != null) {
            val fw = frameBmp.width * 0.5f
            val fh = frameBmp.height * 0.5f
            rectF.set(-fw / 2f, -fh / 2f, fw / 2f, fh / 2f)
            canvas.drawBitmap(frameBmp, null, rectF, paint)
        }

        // Native Indonesian instruction label under the frame
        if (!noIntro && instructionsAlpha > 0.01f) {
            val alphaInt = (instructionsAlpha * 255f).toInt().coerceIn(0, 255)
            instrBgPaint.alpha = (instructionsAlpha * 195f).toInt().coerceIn(0, 255)
            instrTextPaint.alpha = alphaInt
            rectF.set(-88f, 70f, 88f, 98f)
            canvas.drawRoundRect(rectF, 6f, 6f, instrBgPaint)
            canvas.drawText(StringsID.pointAndClick, 0f, 90f, instrTextPaint)
        }

        canvas.restore()
    }

    fun release() {
        if (!snapshotA.isRecycled) snapshotA.recycle()
        if (!snapshotB.isRecycled) snapshotB.recycle()
    }
}
