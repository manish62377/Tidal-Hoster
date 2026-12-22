package com.tidalhoster.app

import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.net.URL

private const val SERVER = "http://127.0.0.1:8080"
private val CYAN = Color.parseColor("#5CE6F5")
private val GREEN = Color.parseColor("#4ADE80")
private val RED = Color.parseColor("#FF2D55")
private val GREY = Color.parseColor("#94A3B8")

class MainActivity : AppCompatActivity() {
    private val ui = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("p", 0) }
    private lateinit var badge: TextView; private lateinit var nodeV: TextView
    private lateinit var status: TextView; private lateinit var info: TextView
    private lateinit var traffic: TextView; private lateinit var stats: List<TextView>
    private lateinit var preview: TextView; private lateinit var logs: TextView
    private var last = Triple(0L, 0L, 0L); private var lastCpu = 0L

    private val poll = object : Runnable {
        override fun run() {
            Thread {
                val j = runCatching {
                    val c = URL("$SERVER/health").openConnection()
                    c.connectTimeout = 800; c.readTimeout = 800
                    JSONObject(c.getInputStream().bufferedReader().readText())
                }.getOrNull()
                val log = runCatching { File(filesDir, "node.log").readLines().takeLast(150) }.getOrDefault(emptyList())
                runOnUiThread { show(j, log) }
            }.start()
            ui.postDelayed(this, 2000)
        }
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun text(s: String, size: Float = 13f, color: Int = GREY, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(2), 0, dp(2))
    }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun box(fill: String, stroke: Int) = GradientDrawable().apply {
        setColor(Color.parseColor(fill)); cornerRadius = dp(12).toFloat(); setStroke(dp(1), stroke)
    }
    private fun card(glow: Boolean, vararg v: View) = column().apply {
        background = box("#1B2638", if (glow) CYAN else Color.parseColor("#334155"))
        setPadding(dp(16), dp(12), dp(16), dp(12)); v.forEach { addView(it) }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(12)) }
    }
    private fun row(vararg v: View) = LinearLayout(this).apply {
        v.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }) }
    }
    private fun button(s: String, fill: String, color: Int = Color.WHITE, click: () -> Unit) =
        text(s, 13f, color, true).apply {
            gravity = Gravity.CENTER; background = box(fill, Color.parseColor("#475569"))
            setPadding(dp(8), dp(14), dp(8), dp(14)); setOnClickListener { click() }
        }
    private fun autoStart() = SwitchCompat(this).apply {
        text = "Auto-Start on App Launch"; setTextColor(Color.WHITE)
        isChecked = prefs.getBoolean("auto", true)
        setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("auto", on).apply() }
    }

    private fun server(action: String) {
        val i = Intent(this, NodeService::class.java).setAction(action)
        if (action == "STOP") startService(i) else ContextCompat.startForegroundService(this, i)
    }
    private fun copyText(s: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("t", s))
        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        val title = text("TIDAL\nHOSTER", 20f, Color.WHITE, true).apply {
            paint.shader = LinearGradient(0f, 0f, dp(100).toFloat(), 0f, CYAN, Color.parseColor("#B06CF5"), Shader.TileMode.CLAMP)
        }
        badge = text("● OFFLINE", 12f, RED, true); nodeV = text("Node --", 12f)
        val logo = ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(10), dp(16), dp(10))
            addView(logo, dp(52), dp(52)); addView(title.apply { setPadding(dp(10), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(column().apply { gravity = Gravity.END; addView(badge); addView(nodeV) })
        }
        status = text("STATUS: STOPPED", 15f, RED, true); info = text("")
        traffic = text("Upload: 0 KB/s • Download: 0 KB/s")
        stats = List(4) { text("--") }
        preview = text("", 11f).apply { typeface = Typeface.MONOSPACE }
        logs = text("", 11f).apply { typeface = Typeface.MONOSPACE; setTextIsSelectable(true) }
        val tiles = listOf("PORT", "CLIENTS", "CPU", "RAM").mapIndexed { i, n -> card(false, text(n, 13f, Color.WHITE, true), stats[i]) }

        val dash = listOf(
            card(true, text("NODE.JS RUNTIME STATUS", 15f, Color.WHITE, true), status, info),
            card(true, text("LOCAL SERVER", 15f, Color.WHITE, true),
                text(SERVER, 21f, CYAN, true).apply { typeface = Typeface.MONOSPACE },
                row(button("OPEN IN BROWSER", "#5CE6F5", Color.BLACK) {
                    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SERVER))) }
                }, button("COPY URL", "#263449") { copyText(SERVER) }),
                row(button("■ STOP SERVER", "#FF2D55") { server("STOP") },
                    button("⟳ RESTART", "#263449") { server("STOP"); ui.postDelayed({ server("START") }, 1200) }),
                autoStart()),
            card(false, text("SERVER TRAFFIC", 13f, Color.WHITE, true), traffic),
            row(tiles[0], tiles[1]), row(tiles[2], tiles[3]),
            card(false, text("REAL-TIME NODE.JS LOGS", 13f, Color.WHITE, true), preview))
        val pages = listOf(dash,
            listOf(row(button("COPY LOGS", "#263449") { copyText(logs.text.toString()) },
                button("CLEAR", "#263449") { File(filesDir, "node.log").writeText("") }), card(false, logs)),
            listOf(card(false, autoStart()), button("START SERVER", "#263449") { server("START") },
                button("BATTERY SETTINGS (background के लिए)", "#263449") {
                    startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }),
            listOf(card(false, text("Tidal Hoster", 18f, Color.WHITE, true),
                text("Version " + packageManager.getPackageInfo(packageName, 0).versionName),
                text("Local Node.js server: $SERVER")))
        ).map { views -> ScrollView(this).apply {
            addView(column().apply { setPadding(dp(14), dp(12), dp(14), dp(12)); views.forEach { addView(it) } })
        } }

        val body = FrameLayout(this).apply { pages.forEach { addView(it) } }
        val tabs = mutableListOf<TextView>()
        fun select(n: Int) = pages.indices.forEach {
            pages[it].visibility = if (it == n) View.VISIBLE else View.GONE
            tabs[it].setTextColor(if (it == n) CYAN else GREY)
        }
        listOf("▦\nDashboard", "›_\nLogs", "⚙\nSettings", "ⓘ\nAbout").forEachIndexed { i, n ->
            tabs.add(text(n, 12f).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(10)); setOnClickListener { select(i) } })
        }
        select(0)
        setContentView(column().apply {
            setBackgroundColor(Color.parseColor("#121B2B")); fitsSystemWindows = true
            addView(header); addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(row(*tabs.toTypedArray()))
        })
        if (b == null && prefs.getBoolean("auto", true)) server("START")
    }

    private fun show(j: JSONObject?, log: List<String>) {
        logs.text = log.joinToString("\n"); preview.text = log.takeLast(4).joinToString("\n")
        val on = j != null
        badge.text = if (on) "● LIVE (ONLINE)" else "● OFFLINE"; badge.setTextColor(if (on) GREEN else RED)
        status.text = if (on) "STATUS: RUNNING (HEALTHY)" else "STATUS: STOPPED"; status.setTextColor(if (on) GREEN else RED)
        if (j == null) {
            info.text = "PID: --\nUptime: 00:00:00"; last = Triple(0L, 0L, 0L); lastCpu = 0
            stats.forEach { it.text = "--" }; return
        }
        val pid = j.optInt("pid"); val s = j.optLong("uptime"); val now = SystemClock.elapsedRealtime()
        val up = j.optLong("up"); val down = j.optLong("down")
        nodeV.text = "Node " + j.optString("node")
        info.text = "PID: $pid   Port: 8080 (Listening)\nUptime: %02d:%02d:%02d   Heap: %.1f MB\n♥ Health Check: 200 OK (every 2s)"
            .format(s / 3600, s / 60 % 60, s % 60, j.optLong("heap") / 1048576.0)
        val cpu = runCatching {
            val f = File("/proc/$pid/stat").readText().substringAfterLast(") ").split(" ")
            f[11].toLong() + f[12].toLong()
        }.getOrDefault(0L)
        val dt = (now - last.first).coerceAtLeast(1)
        if (last.first > 0) {
            traffic.text = "Upload: ${(up - last.second) * 1000 / dt / 1024} KB/s • Download: ${(down - last.third) * 1000 / dt / 1024} KB/s"
            // 1 clock tick = 10 ms
            stats[2].text = "${(cpu - lastCpu) * 1000 / dt}% • Node process"
        }
        last = Triple(now, up, down); lastCpu = cpu
        stats[0].text = "8080 • Active"; stats[1].text = "${j.optInt("clients")} connected"
        stats[3].text = "${j.optLong("rss") / 1048576} MB • Allocated"
    }

    override fun onResume() { super.onResume(); ui.post(poll) }
    override fun onPause() { super.onPause(); ui.removeCallbacks(poll) }
}
