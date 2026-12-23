package com.wbwwb.id.engine

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.Typeface
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

class AssetBank(private val context: Context) {
    val sprites = ConcurrentHashMap<String, SpriteAtlas>()
    val bitmaps = ConcurrentHashMap<String, Bitmap>()
    lateinit var typeface: Typeface
        private set

    private val preloaderBitmaps = listOf(
        "bg_preload" to "sprites/bg_preload.png",
        "bg_preload_2" to "sprites/bg_preload_2.png"
    )
    private val preloaderAtlases = listOf(
        "preload_play" to "sprites/misc/preload_play.json"
    )

    private val mainBitmaps = listOf(
        "bg" to "sprites/bg.png",
        "bg_dark" to "sprites/bg_dark.png",
        "bg_shade" to "sprites/bg_shade.png",
        "cam_frame" to "sprites/cam/cam.png",
        "cam_flash" to "sprites/cam/cam-flash.png",
        "tv" to "sprites/tv.png",
        "chyron" to "sprites/chyron.png",
        "chyron2" to "sprites/chyron2.png",
        "chyron3" to "sprites/chyron3.png",
        "snow" to "sprites/snow.png",
        "laptop" to "sprites/laptop.png",
        "blackout" to "sprites/quote/quote0001.png",
        "credits0001" to "sprites/credits/credits0001.png",
        "credits0002" to "sprites/credits/credits0002.png",
        "credits0003" to "sprites/credits/credits0003.png",
        "credits0004" to "sprites/credits/credits0004.png",
        "credits0005" to "sprites/credits/credits0005.png",
        "credits0006" to "sprites/credits/credits0006.png",
        "credits0007" to "sprites/credits/credits0007.png",
        "credits0008" to "sprites/credits/credits0008.png",
        "facebook" to "sprites/postcredits/facebook.png",
        "twitter" to "sprites/postcredits/twitter.png",
        "logo" to "sprites/postcredits/logo.png"
    )

    private val mainAtlases = listOf(
        "body" to "sprites/peeps/body.json",
        "body_red" to "sprites/peeps/body_red.json",
        "face" to "sprites/peeps/face.json",
        "hat" to "sprites/peeps/hat.json",
        "hatguy" to "sprites/peeps/hatguy.json",
        "lovehat" to "sprites/peeps/lovehat.json",
        "lover_shirt" to "sprites/peeps/lover_shirt.json",
        "lover_panic" to "sprites/peeps/lover_panic.json",
        "hangry" to "sprites/peeps/hangry.json",
        "face_nervous" to "sprites/peeps/face_nervous.json",
        "face_snobby" to "sprites/peeps/face_snobby.json",
        "face_snobby_hmph" to "sprites/peeps/face_snobby_hmph.json",
        "face_angry" to "sprites/peeps/face_angry.json",
        "face_murder" to "sprites/peeps/face_murder.json",
        "happy_weirdo" to "sprites/peeps/happy_weirdo.json",
        "gun" to "sprites/peeps/gun.json",
        "weapon_gun" to "sprites/peeps/weapon_gun.json",
        "weapon_axe" to "sprites/peeps/weapon_axe.json",
        "weapon_bat" to "sprites/peeps/weapon_bat.json",
        "weapon_shotgun" to "sprites/peeps/weapon_shotgun.json",
        "helping" to "sprites/peeps/helping.json",
        "peace" to "sprites/peeps/peace.json",
        "blood" to "sprites/peeps/blood.json",
        "gore" to "sprites/peeps/gore.json",
        "gore_bodies" to "sprites/peeps/gore_bodies.json",
        "cricket" to "sprites/misc/cricket.json",
        "candlelight" to "sprites/misc/candlelight.json",
        "lovers_watching" to "sprites/misc/lovers_watching.json",
        "cursor" to "sprites/misc/cursor.json",
        "end_button" to "sprites/postcredits/end_button.json"
    )

    fun loadPreloaderAssets() {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        for ((key, path) in preloaderBitmaps) {
            loadBitmap(key, path)
        }
        for ((key, path) in preloaderAtlases) {
            loadAtlas(key, path)
        }
    }

    fun loadMainAssetsAsync(
        soundEngine: SoundEngine,
        onProgress: (Float) -> Unit,
        onComplete: () -> Unit
    ) {
        Thread {
            val total = mainBitmaps.size + mainAtlases.size + 1
            var loaded = 0

            for ((key, path) in mainBitmaps) {
                loadBitmap(key, path)
                loaded++
                onProgress(loaded.toFloat() / total.toFloat())
            }
            for ((key, path) in mainAtlases) {
                loadAtlas(key, path)
                loaded++
                onProgress(loaded.toFloat() / total.toFloat())
            }

            soundEngine.loadAll()
            loaded++
            onProgress(1f)
            onComplete()
        }.start()
    }

    private fun loadBitmap(key: String, path: String) {
        if (bitmaps.containsKey(key)) return
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        context.assets.open(path).use { stream ->
            val bmp = BitmapFactory.decodeStream(stream, null, opts)
            if (bmp != null) {
                bitmaps[key] = bmp
            }
        }
    }

    private fun loadAtlas(key: String, jsonPath: String) {
        if (sprites.containsKey(key)) return
        val jsonText = context.assets.open(jsonPath).use { stream ->
            val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
            val text = reader.readText()
            if (text.startsWith("\uFEFF")) text.substring(1) else text
        }
        val root = JSONObject(jsonText)
        val framesObj = root.getJSONObject("frames")
        val metaObj = root.getJSONObject("meta")
        val imageName = metaObj.getString("image")
        val dir = jsonPath.substringBeforeLast('/', "")
        val imagePath = if (dir.isEmpty()) imageName else "$dir/$imageName"

        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val bmp = context.assets.open(imagePath).use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return

        val keys = mutableListOf<String>()
        val iter = framesObj.keys()
        while (iter.hasNext()) {
            keys.add(iter.next())
        }
        keys.sort()

        val rects = ArrayList<Rect>(keys.size)
        var fw = 0
        var fh = 0
        for (k in keys) {
            val f = framesObj.getJSONObject(k).getJSONObject("frame")
            val x = f.getInt("x")
            val y = f.getInt("y")
            val w = f.getInt("w")
            val h = f.getInt("h")
            if (fw == 0) {
                fw = w
                fh = h
            }
            rects.add(Rect(x, y, x + w, y + h))
        }

        sprites[key] = SpriteAtlas(key, bmp, rects, fw, fh)
    }

    fun getBitmap(key: String): Bitmap? = bitmaps[key]

    fun makeMovieClip(key: String, anchorX: Float = 0.5f, anchorY: Float = 1.0f): MovieClip {
        val atlas = sprites[key]
            ?: throw IllegalStateException("Atlas tidak ditemukan: $key")
        return MovieClip(atlas, anchorX = anchorX, anchorY = anchorY)
    }

    fun openAssetFd(path: String): AssetFileDescriptor = context.assets.openFd(path)

    fun release() {
        bitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
        bitmaps.clear()
        sprites.values.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        sprites.clear()
    }
}
