package com.example.maliciousurldetector.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build


object Notifications {
    const val CHANNEL_ID = "risk_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "위험 알림"
            val desc = "의심 URL 감지 시 알려줍니다"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.description = desc
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }
}
