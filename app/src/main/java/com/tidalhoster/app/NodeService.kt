package com.tidalhoster.app

import android.app.*
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import java.io.File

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
                    dir.deleteRecursively()
                    copy("nodejs-project", dir)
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

    private fun copy(src: String, dst: File) {
        val list = assets.list(src)!!
        if (list.isEmpty()) assets.open(src).use { a -> dst.outputStream().use { a.copyTo(it) } }
        else { dst.mkdirs(); list.forEach { copy("$src/$it", File(dst, it)) } }
    }

    // Node एक process में एक ही बार start होता है, इसलिए :node process बंद करते हैं
    private fun quit() {
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, 300)
    }
}
