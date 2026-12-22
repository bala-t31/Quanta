package app.quanta.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.quanta.R
import app.quanta.update.AppUpdate
import app.quanta.update.UpdateActionReceiver

/** Quanta only ever notifies about app updates. */
object Notifications {
    const val CHANNEL_UPDATES = "quanta_updates"
    private const val ID_UPDATE = 200

    fun createChannels(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_UPDATES, "App updates", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pops up when a new version of Quanta is ready."
            },
        )
    }

    fun updateAvailable(context: Context, update: AppUpdate) {
        val download = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, UpdateActionReceiver::class.java).setAction(UpdateActionReceiver.ACTION_DOWNLOAD),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_quanta)
            .setContentTitle("Quanta ${update.version} is here")
            .setContentText("Tap to update — it only takes a moment.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(releaseSummary(update)))
            .setContentIntent(download)
            .addAction(0, "Update now", download)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .build()
        post(context, ID_UPDATE, n)
    }

    fun updateReady(context: Context, update: AppUpdate, installIntent: Intent) {
        val install = PendingIntent.getActivity(context, 2, installIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_quanta)
            .setContentTitle("Quanta ${update.version} is ready")
            .setContentText("Tap to install.")
            .setContentIntent(install)
            .addAction(0, "Install", install)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        post(context, ID_UPDATE, n)
    }

    /** First few lines of the release notes, cleaned of markdown. */
    fun releaseSummary(update: AppUpdate): String {
        val lines = update.notes.lines()
            .map { it.trim().removePrefix("*").removePrefix("-").removePrefix("#").trim() }
            .filter { it.isNotEmpty() && !it.startsWith("http") && !it.contains("Full Changelog") && !it.startsWith("What's Changed") }
            .take(3)
        return if (lines.isEmpty()) "Tap to update — it only takes a moment." else lines.joinToString("\n")
    }

    @SuppressLint("MissingPermission")
    private fun post(context: Context, id: Int, notification: Notification) {
        val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (allowed) NotificationManagerCompat.from(context).notify(id, notification)
    }
}
