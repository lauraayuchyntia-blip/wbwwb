package com.wbwwb.id

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.wbwwb.id.engine.AssetBank
import com.wbwwb.id.engine.ControlMode
import com.wbwwb.id.engine.GameHost
import com.wbwwb.id.engine.SoundEngine
import com.wbwwb.id.engine.StringsID
import com.wbwwb.id.engine.UserPrefs
import com.wbwwb.id.scenes.SceneGame
import com.wbwwb.id.scenes.ScenePreloader
import com.wbwwb.id.scenes.SceneQuote
import com.wbwwb.id.ui.GameSurfaceView

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: UserPrefs
    private lateinit var assetsBank: AssetBank
    private lateinit var soundEngine: SoundEngine
    private lateinit var host: GameHost
    private lateinit var surfaceView: GameSurfaceView
    private lateinit var menuBtn: Button
    private lateinit var doneEditBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()

        prefs = UserPrefs(this)
        assetsBank = AssetBank(this)
        assetsBank.loadPreloaderAssets()
        soundEngine = SoundEngine(this, prefs)

        host = GameHost(
            assets = assetsBank,
            sound = soundEngine,
            prefs = prefs,
            onOpenUrl = { url -> openExternalUrl(url) },
            onShareText = { text -> shareText(text) },
            onSceneChanged = { name ->
                runOnUiThread {
                    val isInteractiveWorld = (name == "Game" || name == "Post_Credits")
                    surfaceView.showControlsInScene = isInteractiveWorld
                }
            }
        )

        surfaceView = GameSurfaceView(this, host)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Minimal floating settings/pause button (top-right, unslop clean style)
        menuBtn = createFloatingPill("MENU").apply {
            setOnClickListener { showPauseSettingsDialog() }
        }
        val menuLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            topMargin = dp(12)
            marginEnd = dp(12)
        }
        root.addView(menuBtn, menuLp)

        // Button shown only while dragging virtual control positions
        doneEditBtn = createFloatingPill(StringsID.doneEditing, Color.parseColor("#E04F3E")).apply {
            visibility = View.GONE
            setOnClickListener {
                surfaceView.editingLayout = false
                visibility = View.GONE
                menuBtn.visibility = View.VISIBLE
            }
        }
        val doneLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            topMargin = dp(56)
        }
        root.addView(doneEditBtn, doneLp)

        setContentView(root)

        host.gotoScene("Preloader") { ScenePreloader(host) }
    }

    private fun createFloatingPill(label: String, bgColor: Int = Color.argb(175, 28, 28, 28)): Button {
        val bg = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(bgColor)
            setStroke(dp(1), Color.argb(110, 255, 255, 255))
        }
        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = bg
            setPadding(dp(14), dp(6), dp(14), dp(6))
            minHeight = dp(34)
            minWidth = dp(64)
        }
    }

    private fun showPauseSettingsDialog() {
        val wasUnpauseable = host.currentScene?.unpauseable == true
        if (!wasUnpauseable) {
            host.paused = true
            soundEngine.pauseAll()
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(12))
            setBackgroundColor(Color.parseColor("#181818"))
        }

        val title = TextView(this).apply {
            text = StringsID.pausedTitle
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(4))
        }
        container.addView(title)

        val hint = TextView(this).apply {
            text = StringsID.pausedHint
            textSize = 12f
            setTextColor(Color.parseColor("#AAAAAA"))
            setPadding(0, 0, 0, dp(12))
        }
        container.addView(hint)

        // Control mode selector
        val modeLabel = TextView(this).apply {
            text = StringsID.controlModeLabel
            textSize = 13f
            setTextColor(Color.parseColor("#E0E0E0"))
            setPadding(0, dp(4), 0, dp(6))
        }
        container.addView(modeLabel)

        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val modeButtons = mutableListOf<Button>()
        fun refreshModeButtons() {
            val active = prefs.controlMode
            modeButtons.forEachIndexed { idx, btn ->
                val isActive = active.id == idx
                btn.setBackgroundColor(if (isActive) Color.parseColor("#E04F3E") else Color.parseColor("#2E2E2E"))
                btn.setTextColor(Color.WHITE)
            }
        }
        listOf(
            ControlMode.DIRECT to StringsID.controlDirect,
            ControlMode.VIRTUAL to StringsID.controlVirtual,
            ControlMode.BOTH to StringsID.controlBoth
        ).forEach { (mode, label) ->
            val btn = Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 11f
                setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    prefs.controlMode = mode
                    refreshModeButtons()
                }
            }
            modeButtons.add(btn)
            modeRow.addView(btn)
        }
        refreshModeButtons()
        container.addView(modeRow)

        // Button size row
        val sizeLabel = TextView(this).apply {
            text = StringsID.buttonSizeLabel
            textSize = 13f
            setTextColor(Color.parseColor("#E0E0E0"))
            setPadding(0, dp(12), 0, dp(6))
        }
        container.addView(sizeLabel)

        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val sizes = listOf(0.8f to StringsID.sizeSmall, 1.0f to StringsID.sizeMedium, 1.25f to StringsID.sizeLarge)
        val sizeBtns = mutableListOf<Button>()
        fun refreshSizeButtons() {
            val cur = prefs.buttonScale
            sizeBtns.forEachIndexed { idx, btn ->
                val active = kotlin.math.abs(cur - sizes[idx].first) < 0.08f
                btn.setBackgroundColor(if (active) Color.parseColor("#E04F3E") else Color.parseColor("#2E2E2E"))
                btn.setTextColor(Color.WHITE)
            }
        }
        sizes.forEach { (scale, label) ->
            val btn = Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 11f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    prefs.buttonScale = scale
                    refreshSizeButtons()
                }
            }
            sizeBtns.add(btn)
            sizeRow.addView(btn)
        }
        refreshSizeButtons()
        container.addView(sizeRow)

        // Sound toggle + Edit Position
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(4))
        }
        val soundBtn = Button(this).apply {
            text = if (prefs.soundMuted) StringsID.soundOff else StringsID.soundOn
            isAllCaps = false
            textSize = 12f
            setBackgroundColor(Color.parseColor("#2E2E2E"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
            setOnClickListener {
                val next = !prefs.soundMuted
                soundEngine.setMuted(next)
                text = if (next) StringsID.soundOff else StringsID.soundOn
            }
        }
        actionRow.addView(soundBtn)

        val dialog = AlertDialog.Builder(this)
            .setView(container)
            .setCancelable(true)
            .setPositiveButton(StringsID.resume) { d, _ -> d.dismiss() }
            .setNeutralButton(StringsID.restart) { d, _ ->
                d.dismiss()
                soundEngine.stopAllBgm()
                host.paused = false
                host.gotoScene("Quote") { SceneQuote(host) }
            }
            .create()

        val editPosBtn = Button(this).apply {
            text = StringsID.editPosition
            isAllCaps = false
            textSize = 12f
            setBackgroundColor(Color.parseColor("#2E2E2E"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                dialog.dismiss()
                host.paused = false
                soundEngine.resumeAll()
                surfaceView.editingLayout = true
                menuBtn.visibility = View.GONE
                doneEditBtn.visibility = View.VISIBLE
            }
        }
        actionRow.addView(editPosBtn)
        container.addView(actionRow)

        val resetPosBtn = Button(this).apply {
            text = StringsID.resetPosition
            isAllCaps = false
            textSize = 11f
            setBackgroundColor(Color.parseColor("#222222"))
            setTextColor(Color.parseColor("#BBBBBB"))
            setOnClickListener {
                prefs.resetPositions()
                refreshSizeButtons()
            }
        }
        container.addView(resetPosBtn)

        dialog.setOnDismissListener {
            if (!surfaceView.editingLayout) {
                host.paused = false
                soundEngine.resumeAll()
            }
            hideSystemUI()
        }
        dialog.show()
    }

    private fun openExternalUrl(url: String) {
        runOnUiThread {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
            }
        }
    }

    private fun shareText(text: String) {
        runOnUiThread {
            try {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(intent, StringsID.shareThePain))
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    override fun onPause() {
        super.onPause()
        host.paused = true
        soundEngine.pauseAll()
    }

    override fun onResume() {
        super.onResume()
        hideSystemUI()
        if (host.currentScene?.unpauseable == true || !surfaceView.editingLayout) {
            host.paused = false
            soundEngine.resumeAll()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        host.currentScene?.onDestroy()
        soundEngine.release()
        assetsBank.release()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
