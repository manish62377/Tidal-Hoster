package com.tidalhoster.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.tidalhoster.app.databinding.ActivityMainBinding
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val statusHandler = Handler(Looper.getMainLooper())
    private var isChecking = false

    private val checkStatusRunnable = object : Runnable {
        override fun run() {
            checkNodeServerHealth()
            statusHandler.postDelayed(this, 1500) // हर 1.5 सेकंड में रियल-टाइम अपडेट
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. ऐप खुलते ही Node.js Service को फ़ोर्स-स्टार्ट करना (Auto-Start)
        forceStartNodeService()

        // 2. UI Click Listeners
        binding.btnOpenBrowser.setOnClickListener {
            if (NodeService.currentStatus == "RUNNING") {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://127.0.0.1:8080"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "Server is starting or offline", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCopyUrl.setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("URL", "http://127.0.0.1:8080")
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "URL Copied!", Toast.LENGTH_SHORT).show()
        }

        binding.btnStopServer.setOnClickListener {
            val intent = Intent(this, NodeService::class.java).apply {
                action = NodeService.ACTION_STOP
            }
            startService(intent)
            updateUIStoppedState()
        }

        binding.btnRestart.setOnClickListener {
            forceStartNodeService()
        }

        binding.toggleAutoStart.isChecked = true
    }

    override fun onResume() {
        super.onResume()
        isChecking = true
        statusHandler.post(checkStatusRunnable)
    }

    override fun onPause() {
        super.onPause()
        isChecking = false
        statusHandler.removeCallbacks(checkStatusRunnable)
    }

    private fun forceStartNodeService() {
        binding.tvRuntimeStatus.text = "STATUS: STARTING..."
        binding.tvRuntimeStatus.setTextColor(getColor(android.R.color.holo_orange_light))
        
        val intent = Intent(this, NodeService::class.java).apply {
            action = NodeService.ACTION_START
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun checkNodeServerHealth() {
        Thread {
            try {
                val url = URL("http://127.0.0.1:8080/health")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 800
                conn.readTimeout = 800
                val code = conn.responseCode
                
                if (code == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = reader.readText()
                    reader.close()
                    val json = JSONObject(response)
                    val uptimeSeconds = json.optLong("uptime", 0)
                    val pid = json.optInt("pid", 0)
                    val memory = json.optString("memoryMB", "24.8")

                    runOnUiThread {
                        binding.tvRuntimeStatus.text = "STATUS: RUNNING (HEALTHY)"
                        binding.tvRuntimeStatus.setTextColor(getColor(android.R.color.holo_green_light))
                        binding.tvPid.text = "PID: $pid (ARM64-v8a)"
                        binding.tvUptime.text = "Uptime: ${formatUptime(uptimeSeconds)}"
                        binding.tvMemory.text = "Memory Heap: $memory MB"
                        binding.tvHealthCheck.text = "Health Check: 200 OK (every 1.5s)"
                        
                        binding.tvServerLiveBadge.text = "• LIVE (ONLINE)"
                        binding.tvServerLiveBadge.setBackgroundResource(R.drawable.badge_green_bg)
                        
                        // Real-time log preview
                        binding.tvLogsPreview.text = """
                            ► [Node.js] Runtime process active on arm64-v8a
                            ► [HTTP] Express server listening on http://127.0.0.1:8080
                            ► [Health] PID $pid responsive • Uptime: ${uptimeSeconds}s
                        """.trimIndent()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread {
                    if (NodeService.currentStatus == "STOPPED") {
                        updateUIStoppedState()
                    } else {
                        binding.tvRuntimeStatus.text = "STATUS: STARTING..."
                        binding.tvRuntimeStatus.setTextColor(getColor(android.R.color.holo_orange_light))
                    }
                }
            }
        }.start()
    }

    private fun updateUIStoppedState() {
        binding.tvRuntimeStatus.text = "STATUS: STOPPED"
        binding.tvRuntimeStatus.setTextColor(getColor(android.R.color.holo_red_light))
        binding.tvPid.text = "PID: --"
        binding.tvUptime.text = "Uptime: 00:00:00"
        binding.tvMemory.text = "Memory Heap: 0 MB"
        binding.tvServerLiveBadge.text = "• OFFLINE"
        binding.tvLogsPreview.text = "► [Node.js] Service stopped by user"
    }

    private fun formatUptime(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }
}
