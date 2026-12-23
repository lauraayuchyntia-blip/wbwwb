package com.wbwwb.id.engine

import android.graphics.Canvas
import android.graphics.Paint

interface Scene {
    val unpauseable: Boolean get() = false

    fun update()
    fun render(canvas: Canvas, paint: Paint)

    fun onPointerMove(x: Float, y: Float) {}
    fun onPointerDown(x: Float, y: Float) {}
    fun onPointerUp(x: Float, y: Float) {}
    fun onShutterPressed() {}
    fun onDestroy() {}
}

class GameHost(
    val assets: AssetBank,
    val sound: SoundEngine,
    val prefs: UserPrefs,
    val onOpenUrl: (String) -> Unit,
    val onShareText: (String) -> Unit,
    val onSceneChanged: (String) -> Unit
) {
    @Volatile var currentScene: Scene? = null
    @Volatile var paused: Boolean = false
    val scheduler = TickScheduler()

    fun gotoScene(name: String, factory: () -> Scene) {
        currentScene?.onDestroy()
        scheduler.clear()
        currentScene = factory()
        onSceneChanged(name)
    }

    fun update() {
        if (paused) return
        scheduler.update()
        currentScene?.update()
    }

    fun render(canvas: Canvas, paint: Paint) {
        currentScene?.render(canvas, paint)
    }
}
