package com.wbwwb.id.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.wbwwb.id.engine.ControlMode
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.GameHost
import com.wbwwb.id.engine.StringsID
import com.wbwwb.id.scenes.GameWorldScene
import kotlin.math.hypot
import kotlin.math.min

class GameSurfaceView(
    context: Context,
    val host: GameHost
) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private var gameThread: Thread? = null
    @Volatile private var running = false
    private val renderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Letterbox mapping (virtual 960x540 -> physical screen)
    private var viewScale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var surfaceW = 1f
    private var surfaceH = 1f

    // Virtual joystick & shutter state
    @Volatile var showControlsInScene = false
    @Volatile var editingLayout = false

    private var joyPointerId = -1
    private var shutterPointerId = -1
    private var directPointerId = -1
    private var joyDx = 0f
    private var joyDy = 0f
    private var shutterPressed = false
    private var editDragTarget = 0 // 0=none, 1=joy, 2=shutter

    // Keyboard / gamepad directional state
    private var keyLeft = false
    private var keyRight = false
    private var keyUp = false
    private var keyDown = false
    private var axisX = 0f
    private var axisY = 0f

    // UI paints (calm unslop neutral dark translucent + one broadcast-red accent)
    private val joyBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(95, 22, 22, 22)
        style = Paint.Style.FILL
    }
    private val joyRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(145, 240, 240, 240)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val joyKnobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 245, 245, 245)
        style = Paint.Style.FILL
    }
    private val shutterBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 224, 79, 62) // Broadcast red accent
        style = Paint.Style.FILL
    }
    private val shutterRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val editHintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 20, 20, 20)
    }
    private val editHintRect = RectF()

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        running = true
        gameThread = Thread(this, "WBWWB-GameLoop").apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        surfaceW = width.toFloat().coerceAtLeast(1f)
        surfaceH = height.toFloat().coerceAtLeast(1f)
        val sx = surfaceW / GameConfig.WIDTH
        val sy = surfaceH / GameConfig.HEIGHT
        viewScale = min(sx, sy)
        offsetX = (surfaceW - GameConfig.WIDTH * viewScale) / 2f
        offsetY = (surfaceH - GameConfig.HEIGHT * viewScale) / 2f
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
        try {
            gameThread?.join(500L)
        } catch (_: InterruptedException) {
        }
        gameThread = null
    }

    override fun run() {
        val frameNs = 1_000_000_000L / GameConfig.FPS
        var nextTime = System.nanoTime()

        while (running) {
            applyDirectionalInput()
            host.update()

            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    canvas.drawColor(Color.BLACK)
                    canvas.save()
                    canvas.translate(offsetX, offsetY)
                    canvas.scale(viewScale, viewScale)
                    host.render(canvas, renderPaint)
                    canvas.restore()

                    if (shouldDrawVirtualControls() || editingLayout) {
                        drawVirtualControls(canvas)
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                    }
                }
            }

            nextTime += frameNs
            val sleepMs = (nextTime - System.nanoTime()) / 1_000_000L
            if (sleepMs > 0L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                }
            } else {
                nextTime = System.nanoTime()
            }
        }
    }

    private fun shouldDrawVirtualControls(): Boolean {
        val mode = host.prefs.controlMode
        return showControlsInScene && (mode == ControlMode.VIRTUAL || mode == ControlMode.BOTH)
    }

    private fun joyRadius(): Float = (min(surfaceW, surfaceH) * 0.125f) * host.prefs.buttonScale
    private fun shutterRadius(): Float = (min(surfaceW, surfaceH) * 0.095f) * host.prefs.buttonScale
    private fun joyCenterX(): Float = surfaceW * host.prefs.joystickX
    private fun joyCenterY(): Float = surfaceH * host.prefs.joystickY
    private fun shutterCenterX(): Float = surfaceW * host.prefs.shutterX
    private fun shutterCenterY(): Float = surfaceH * host.prefs.shutterY

    private fun drawVirtualControls(canvas: Canvas) {
        val jx = joyCenterX()
        val jy = joyCenterY()
        val jr = joyRadius()

        val sx = shutterCenterX()
        val sy = shutterCenterY()
        val sr = shutterRadius()

        // Virtual analog joystick
        canvas.drawCircle(jx, jy, jr, joyBasePaint)
        canvas.drawCircle(jx, jy, jr, joyRingPaint)
        val knobX = jx + joyDx * (jr * 0.55f)
        val knobY = jy + joyDy * (jr * 0.55f)
        canvas.drawCircle(knobX, knobY, jr * 0.42f, joyKnobPaint)

        // Shutter button
        shutterBgPaint.color = if (shutterPressed) {
            Color.argb(235, 255, 110, 92)
        } else {
            Color.argb(185, 224, 79, 62)
        }
        canvas.drawCircle(sx, sy, sr, shutterBgPaint)
        canvas.drawCircle(sx, sy, sr, shutterRingPaint)
        labelPaint.textSize = sr * 0.31f
        canvas.drawText(StringsID.shutterLabel, sx, sy + labelPaint.textSize * 0.35f, labelPaint)

        if (editingLayout) {
            labelPaint.textSize = min(surfaceW, surfaceH) * 0.04f
            val msg = "Seret Analog & Tombol JEPRET untuk atur posisi"
            val w = labelPaint.measureText(msg) + 48f
            val h = labelPaint.textSize + 24f
            editHintRect.set(surfaceW / 2f - w / 2f, 24f, surfaceW / 2f + w / 2f, 24f + h)
            canvas.drawRoundRect(editHintRect, 12f, 12f, editHintBg)
            canvas.drawText(msg, surfaceW / 2f, 24f + h * 0.68f, labelPaint)
        }
    }

    private fun applyDirectionalInput() {
        val scene = host.currentScene as? GameWorldScene ?: return
        var mx = joyDx + axisX
        var my = joyDy + axisY
        if (keyLeft) mx -= 1f
        if (keyRight) mx += 1f
        if (keyUp) my -= 1f
        if (keyDown) my += 1f

        val len = hypot(mx, my)
        if (len > 0.08f) {
            val scale = if (len > 1f) 1f / len else 1f
            val moveSpeed = 7.5f
            scene.camera.moveBy(mx * scale * moveSpeed, my * scale * moveSpeed)
        }
    }

    private fun toGameX(px: Float): Float = (px - offsetX) / viewScale
    private fun toGameY(py: Float): Float = (py - offsetY) / viewScale

    private fun hitJoystick(px: Float, py: Float): Boolean {
        val r = joyRadius() * 1.25f
        return hypot(px - joyCenterX(), py - joyCenterY()) <= r
    }

    private fun hitShutter(px: Float, py: Float): Boolean {
        val r = shutterRadius() * 1.25f
        return hypot(px - shutterCenterX(), py - shutterCenterY()) <= r
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (host.paused) return true

        val action = event.actionMasked
        val idx = event.actionIndex
        val pointerId = event.getPointerId(idx)
        val px = event.getX(idx)
        val py = event.getY(idx)

        // Layout reposition mode
        if (editingLayout) {
            when (action) {
                MotionEvent.ACTION_DOWN -> {
                    editDragTarget = when {
                        hitJoystick(px, py) -> 1
                        hitShutter(px, py) -> 2
                        else -> 0
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (editDragTarget == 1) {
                        host.prefs.joystickX = px / surfaceW
                        host.prefs.joystickY = py / surfaceH
                    } else if (editDragTarget == 2) {
                        host.prefs.shutterX = px / surfaceW
                        host.prefs.shutterY = py / surfaceH
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    editDragTarget = 0
                }
            }
            return true
        }

        val mode = host.prefs.controlMode
        val useVirtual = shouldDrawVirtualControls()
        val allowDirect = !showControlsInScene || mode == ControlMode.DIRECT || mode == ControlMode.BOTH

        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (useVirtual && joyPointerId == -1 && hitJoystick(px, py)) {
                    joyPointerId = pointerId
                    updateJoystick(px, py)
                    return true
                }
                if (useVirtual && shutterPointerId == -1 && hitShutter(px, py)) {
                    shutterPointerId = pointerId
                    shutterPressed = true
                    host.currentScene?.onShutterPressed()
                    return true
                }
                if (allowDirect && directPointerId == -1) {
                    directPointerId = pointerId
                    host.currentScene?.onPointerDown(toGameX(px), toGameY(py))
                    return true
                }
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)
                    val mx = event.getX(i)
                    val my = event.getY(i)
                    when (id) {
                        joyPointerId -> updateJoystick(mx, my)
                        directPointerId -> host.currentScene?.onPointerMove(toGameX(mx), toGameY(my))
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                when (pointerId) {
                    joyPointerId -> {
                        joyPointerId = -1
                        joyDx = 0f
                        joyDy = 0f
                    }
                    shutterPointerId -> {
                        shutterPointerId = -1
                        shutterPressed = false
                    }
                    directPointerId -> {
                        directPointerId = -1
                        if (action != MotionEvent.ACTION_CANCEL) {
                            host.currentScene?.onPointerUp(toGameX(px), toGameY(py))
                        }
                    }
                }
            }
        }
        return true
    }

    private fun updateJoystick(px: Float, py: Float) {
        val jr = joyRadius().coerceAtLeast(1f)
        val dx = (px - joyCenterX()) / jr
        val dy = (py - joyCenterY()) / jr
        val dist = hypot(dx, dy)
        if (dist > 1f) {
            joyDx = dx / dist
            joyDy = dy / dist
        } else {
            joyDx = dx
            joyDy = dy
        }
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val x = event.getAxisValue(MotionEvent.AXIS_X)
        val y = event.getAxisValue(MotionEvent.AXIS_Y)
        axisX = if (kotlin.math.abs(x) > 0.12f) x else 0f
        axisY = if (kotlin.math.abs(y) > 0.12f) y else 0f
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { keyLeft = true; true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { keyRight = true; true }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { keyUp = true; true }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> { keyDown = true; true }
            KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BUTTON_A -> {
                host.currentScene?.onShutterPressed()
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> { keyLeft = false; true }
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> { keyRight = false; true }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> { keyUp = false; true }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> { keyDown = false; true }
            else -> super.onKeyUp(keyCode, event)
        }
    }
}
