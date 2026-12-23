package com.wbwwb.id.entities

import android.graphics.Canvas
import android.graphics.Paint
import com.wbwwb.id.engine.GameConfig
import com.wbwwb.id.engine.MovieClip
import com.wbwwb.id.scenes.GameWorldScene

open class Prop(val scene: GameWorldScene) {
    open val className: String = "Prop"
    var x: Float = 0f
    var y: Float = 0f
    var z: Float? = null
    var width: Float = 50f
    var height: Float = 50f
    var rotation: Float = 0f
    var pivotY: Float = 0f
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var dead: Boolean = false

    open fun update() {}
    open fun render(canvas: Canvas, paint: Paint) {}

    open fun kill() {
        dead = true
        scene.world.removeProp(this)
    }

    open fun sortY(): Float = y
}

class World(val scene: GameWorldScene, private val bgKey: String = "bg") {
    val bgItems = mutableListOf<Prop>()
    val props = mutableListOf<Prop>()
    val peeps = mutableListOf<Peep>()
    var drawShadeOverlay: Boolean = false

    var pivotX: Float = GameConfig.WIDTH / 2f
    var pivotY: Float = GameConfig.HEIGHT / 2f
    var scale: Float = 1f

    fun addBg(prop: Prop) {
        bgItems.add(prop)
    }

    fun addProp(prop: Prop) {
        if (!props.contains(prop)) props.add(prop)
    }

    fun removeProp(prop: Prop) {
        props.remove(prop)
        if (prop is Peep) peeps.remove(prop)
    }

    fun addPeep(peep: Peep) {
        if (!peeps.contains(peep)) peeps.add(peep)
        addProp(peep)
    }

    fun clearPeeps() {
        val copy = peeps.toList()
        for (p in copy) p.kill()
    }

    fun addBalancedPeeps(howMany: Int = 1) {
        var circleCount = 0
        var squareCount = 0
        for (p in peeps) {
            if (p is NormalPeep && p.className == "NormalPeep") {
                if (p.peepType == "circle") circleCount++
                if (p.peepType == "square") squareCount++
            }
        }
        repeat(howMany) {
            val peep = NormalPeep(scene)
            if (circleCount < squareCount) {
                peep.setType("circle")
                circleCount++
            } else {
                peep.setType("square")
                squareCount++
            }
            addPeep(peep)
        }
    }

    fun replacePeep(oldPeep: Peep, newPeep: Peep): Peep {
        newPeep.x = oldPeep.x
        newPeep.y = oldPeep.y
        if (!peeps.contains(newPeep)) addPeep(newPeep)
        oldPeep.kill()
        return newPeep
    }

    fun replaceWatcher(type: String, newPeep: Peep): Peep? {
        val watchers = peeps.filter { it.peepType == type && it.isWatching }
        if (watchers.isEmpty()) {
            addPeep(newPeep)
            newPeep.watchTV()
            return newPeep
        }
        val watcher = watchers.random()
        replacePeep(watcher, newPeep)
        newPeep.watchTV()
        return newPeep
    }

    fun update() {
        for (bg in bgItems.toList()) bg.update()
        for (p in props.toList()) {
            if (!p.dead) p.update()
        }
        props.sortBy { it.sortY() }
    }

    fun render(canvas: Canvas, paint: Paint) {
        canvas.save()
        canvas.translate(GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f)
        canvas.scale(scale, scale)
        canvas.translate(-pivotX, -pivotY)

        renderWorldSpace(canvas, paint)

        canvas.restore()
    }

    fun renderWorldSpace(canvas: Canvas, paint: Paint) {
        val bg = scene.host.assets.getBitmap(bgKey)
        if (bg != null) {
            canvas.drawBitmap(bg, -100f, -100f, paint)
        }
        for (item in bgItems) {
            item.render(canvas, paint)
        }
        if (drawShadeOverlay) {
            val shade = scene.host.assets.getBitmap("bg_shade")
            if (shade != null) {
                canvas.drawBitmap(shade, 0f, 0f, paint)
            }
        }
        for (p in props) {
            if (!p.dead) p.render(canvas, paint)
        }
    }
}

open class AnimationProp(scene: GameWorldScene) : Prop(scene) {
    protected lateinit var mc: MovieClip
    private val drawingScale = 0.65f

    protected fun initClip(xPos: Float, yPos: Float, spriteKey: String) {
        x = xPos
        y = yPos
        mc = scene.host.assets.makeMovieClip(spriteKey, anchorX = 0.5f, anchorY = 1.0f)
        mc.scaleX = drawingScale
        mc.scaleY = drawingScale
        width = mc.atlas.frameWidth * drawingScale
        height = mc.atlas.frameHeight * drawingScale
    }

    open fun updateAnimation() {}

    override fun update() {
        updateAnimation()
    }

    override fun render(canvas: Canvas, paint: Paint) {
        if (!::mc.isInitialized) return
        canvas.save()
        canvas.translate(x, y)
        mc.draw(canvas, paint)
        canvas.restore()
    }
}
