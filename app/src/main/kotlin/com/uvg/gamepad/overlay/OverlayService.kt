package com.uvg.gamepad.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.widget.Toast
import com.uvg.gamepad.MainActivity
import com.uvg.gamepad.bridge.ShizukuBridge
import com.uvg.gamepad.data.AppStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** Foreground service giữ overlay sống khi chuyển sang game/app khác. */
class OverlayService : Service() {
    private var manager: OverlayManager? = null
    private var scope: CoroutineScope? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        AppStore.init(applicationContext)
        ShizukuBridge.init(applicationContext)
        createChannel()
        val n = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Chưa cấp quyền hiển thị trên ứng dụng khác", Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = s
        val m = OverlayManager(this, s, object : OverlayManager.Host {
            override fun openApp(route: String?) {
                val i = Intent(this@OverlayService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (route != null) i.putExtra(MainActivity.EXTRA_ROUTE, route)
                startActivity(i)
            }

            override fun requestStop() {
                stopSelf()
            }
        })
        manager = m
        m.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_ENABLE -> manager?.enableGamepad()
            ACTION_DISABLE -> manager?.disableGamepad()
            ACTION_EDIT -> manager?.startEditing()
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        manager?.onConfigurationChanged()
    }

    override fun onDestroy() {
        manager?.stop()
        manager = null
        scope?.cancel()
        scope = null
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Nút nổi Gamepad", NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), "Dừng", stop,
        ).build()
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Universal Gamepad")
            .setContentText("Nút nổi đang chạy")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(stopAction)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.uvg.gamepad.STOP"
        const val ACTION_ENABLE = "com.uvg.gamepad.ENABLE"
        const val ACTION_DISABLE = "com.uvg.gamepad.DISABLE"
        const val ACTION_EDIT = "com.uvg.gamepad.EDIT"
        private const val CHANNEL_ID = "overlay"
        private const val NOTIF_ID = 1

        /** Khởi động (hoặc gửi lệnh tới) service. Phải gọi khi app đang ở foreground. */
        fun send(context: Context, action: String?) {
            val i = Intent(context, OverlayService::class.java)
            if (action != null) i.action = action
            context.startForegroundService(i)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
