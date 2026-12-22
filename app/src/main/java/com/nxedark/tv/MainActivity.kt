package com.nxedark.tv

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var clockView: TextView
    private lateinit var contentScroll: ScrollView
    private lateinit var contentColumn: LinearLayout
    private val tabViews = mutableListOf<TextView>()
    private var selectedTab = 0

    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            clockHandler.postDelayed(this, 15_000)
        }
    }

    private data class Tile(
        val title: String,
        val subtitle: String,
        val action: Action,
        val payload: String = ""
    )

    private enum class Action { OPEN_PACKAGE, OPEN_INTENT, SCREENSAVER, HOME }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        selectTab(0)
        focusFirstTile()
    }

    override fun onResume() {
        super.onResume()
        updateClock()
        clockHandler.post(clockTick)
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockTick)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        root.addView(RibbonView(this), FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(32), dp(18), dp(32), dp(10))
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(TextView(this).apply {
            text = "NXE"
            textSize = 30f
            setTextColor(Color.parseColor("#39FF14"))
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.15f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        clockView = TextView(this).apply {
            textSize = 22f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.END
        }
        topBar.addView(clockView)
        column.addView(topBar)

        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(32), dp(4), dp(32), dp(12))
        }
        listOf("Inicio", "Juegos", "Multimedia", "Sistema").forEachIndexed { idx, name ->
            val tab = TextView(this).apply {
                text = name
                textSize = 18f
                setTextColor(Color.WHITE)
                setPadding(dp(22), dp(10), dp(22), dp(10))
                isFocusable = true
                isClickable = true
                setBackgroundResource(R.drawable.tab_bg)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(8) }
                setOnClickListener { selectTab(idx) }
                setOnFocusChangeListener { _, has -> if (has) selectTab(idx) }
            }
            tabViews.add(tab)
            tabRow.addView(tab)
        }
        column.addView(tabRow)

        contentScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            isFocusable = false
        }
        contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(32), dp(8), dp(32), dp(24))
        }
        contentScroll.addView(contentColumn, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        column.addView(contentScroll)

        root.addView(column)
        setContentView(root)
    }

    private fun updateClock() {
        clockView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    private fun selectTab(index: Int) {
        selectedTab = index
        tabViews.forEachIndexed { i, tab ->
            tab.isSelected = (i == index)
            tab.setTextColor(if (i == index) Color.BLACK else Color.WHITE)
        }
        buildContentForTab(index)
        contentScroll.post { contentScroll.scrollTo(0, 0) }
    }

    private fun buildContentForTab(index: Int) {
        contentColumn.removeAllViews()
        val tiles = when (index) {
            0 -> inicioTiles()
            1 -> juegosTiles()
            2 -> multimediaTiles()
            3 -> sistemaTiles()
            else -> emptyList()
        }
        if (tiles.isEmpty()) return

        var i = 0
        while (i < tiles.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            row.addView(makeTile(tiles[i]),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginEnd = dp(12) })
            if (i + 1 < tiles.size) {
                row.addView(makeTile(tiles[i + 1]),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            } else {
                row.addView(View(this),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            contentColumn.addView(row)
            i += 2
        }
    }

    private fun makeTile(tile: Tile): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            isFocusable = true
            isClickable = true
            setBackgroundResource(R.drawable.tile_bg)
        }
        container.addView(View(this).apply {
            setBackgroundColor(Color.parseColor("#39FF14"))
            layoutParams = LinearLayout.LayoutParams(dp(4), ViewGroup.LayoutParams.MATCH_PARENT)
        })
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(this).apply {
            text = tile.title
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        textCol.addView(TextView(this).apply {
            text = tile.subtitle
            textSize = 13f
            setTextColor(Color.parseColor("#B0C4B0"))
            setPadding(0, dp(2), 0, 0)
        })
        container.addView(textCol)
        container.setOnClickListener { perform(tile) }
        return container
    }

    private fun perform(tile: Tile) {
        when (tile.action) {
            Action.OPEN_PACKAGE -> if (!launchPackage(tile.payload)) launchSettings()
            Action.OPEN_INTENT -> try {
                startActivity(Intent(tile.payload).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {}
            Action.SCREENSAVER -> startActivity(Intent(this, SkyPreviewActivity::class.java))
            Action.HOME -> goHomeLauncher()
        }
    }

    private fun launchSettings() = try {
        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}

    private fun launchPackage(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try { startActivity(intent); true } catch (_: Exception) { false }
    }

    private fun goHomeLauncher() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolved = packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolved?.activityInfo?.packageName == packageName) finishAffinity()
        else try { startActivity(home) } catch (_: Exception) { finishAffinity() }
    }

    private fun focusFirstTile() {
        contentColumn.post {
            fun find(v: View): View? {
                if (v.isFocusable && v !is ScrollView) return v
                if (v is ViewGroup) for (i in 0 until v.childCount) {
                    find(v.getChildAt(i))?.let { return it }
                }
                return null
            }
            find(contentColumn)?.requestFocus()
        }
    }

    private fun inicioTiles() = listOf(
        Tile("Ajustes", "Configuración del sistema", Action.OPEN_INTENT, Settings.ACTION_SETTINGS),
        Tile("Wi-Fi", "Redes inalámbricas", Action.OPEN_INTENT, Settings.ACTION_WIFI_SETTINGS),
        Tile("Apps instaladas", "Administrar aplicaciones", Action.OPEN_INTENT, Settings.ACTION_APPLICATION_SETTINGS),
        Tile("Pantalla", "Brillo y proyección", Action.OPEN_INTENT, Settings.ACTION_DISPLAY_SETTINGS)
    )

    private fun juegosTiles() = listOf(
        Tile("Google Play", "Tienda de aplicaciones", Action.OPEN_PACKAGE, "com.android.vending"),
        Tile("Play Games", "Juegos y logros", Action.OPEN_PACKAGE, "com.google.android.play.games"),
        Tile("Xbox Game Pass", "Cloud gaming", Action.OPEN_PACKAGE, "com.microsoft.xcloud"),
        Tile("Steam Link", "Streaming desde PC", Action.OPEN_PACKAGE, "com.valvesoftware.steamlink")
    )

    private fun multimediaTiles() = listOf(
        Tile("TV TCL", "Canales y entrada HDMI", Action.OPEN_PACKAGE, "com.tcl.tv"),
        Tile("YouTube", "Videos en TV", Action.OPEN_PACKAGE, "com.google.android.youtube.tv"),
        Tile("Netflix", "Películas y series", Action.OPEN_PACKAGE, "com.netflix.ninja"),
        Tile("Prime Video", "Amazon Prime", Action.OPEN_PACKAGE, "com.amazon.amazonvideo.livingroom"),
        Tile("Disney+", "Disney Plus", Action.OPEN_PACKAGE, "com.disney.disneyplus"),
        Tile("Spotify", "Música", Action.OPEN_PACKAGE, "com.spotify.tv.android")
    )

    private fun sistemaTiles() = listOf(
        Tile("Configuración", "Ajustes generales", Action.OPEN_INTENT, Settings.ACTION_SETTINGS),
        Tile("Aplicaciones", "Gestionar apps", Action.OPEN_INTENT, Settings.ACTION_APPLICATION_SETTINGS),
        Tile("Almacenamiento", "Espacio disponible", Action.OPEN_INTENT, Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
        Tile("Acerca de", "Información del dispositivo", Action.OPEN_INTENT, Settings.ACTION_DEVICE_INFO_SETTINGS),
        Tile("Probar salvapantallas", "Cielo de Toluca", Action.SCREENSAVER),
        Tile("Launcher original", "Volver al inicio", Action.HOME)
    )
}
