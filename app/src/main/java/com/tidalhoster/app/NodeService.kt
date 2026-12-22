package com.tidalhoster.app

import android.app.*
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import java.io.File
import java.util.zip.ZipFile

class NodeService : Service() {
    private external fun startNode(script: String)
    private var started = false
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        if (i?.action == "STOP") { quit(); return START_NOT_STICKY }
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("srv", "Server", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, javaClass).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, NotificationCompat.Builder(this, "srv").setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle("Tidal Hoster").setContentText("http://127.0.0.1:8080").addAction(0, "Stop", stop).build())
        if (!started) {
            started = true
            Thread(null, {
                try {
                    val dir = File(filesDir, "nodejs-project")
                    val mark = File(filesDir, "installed")
                    val stamp = packageManager.getPackageInfo(packageName, 0).lastUpdateTime.toString()
                    if (!mark.exists() || mark.readText() != stamp) {
                        File(filesDir, "node.log").writeText("Preparing server files...\n")
                        dir.deleteRecursively()
                        ZipFile(applicationInfo.sourceDir).use { zip ->
                            zip.entries().asSequence()
                                .filter { !it.isDirectory && it.name.startsWith("assets/nodejs-project/") }
                                .forEach { e ->
                                    val out = File(filesDir, e.name.removePrefix("assets/"))
                                    out.parentFile?.mkdirs()
                                    zip.getInputStream(e).use { i -> out.outputStream().use { i.copyTo(it) } }
                                }
                        }
                        mark.writeText(stamp)
                    }
                    File(filesDir, "node.log").appendText("Loading Node.js runtime...\n")
                    System.loadLibrary("node"); System.loadLibrary("bridge")
                    startNode(File(dir, "main.js").path)
                } catch (e: Throwable) {
                    File(filesDir, "node.log").appendText("START FAILED: $e\n")
                }
                quit()
            }, "node", 2L * 1024 * 1024).start()
        }
        return START_STICKY
    }

    private fun quit() {
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, 300)
    }
}
