package org.eachroot.kinpage.mobile

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

internal class PublishNotifier(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notified = mutableSetOf<String>()

    fun notifyTask(task: PublishTask) {
        if (!task.status.finished) return
        val key = "${task.id}:${task.status.name}:${task.hosted}"
        synchronized(notified) {
            if (!notified.add(key)) return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel()
        val appLanguage = (context.applicationContext as? KinPageApp)?.prefs?.appLanguage ?: AppLanguage.System
        val chinese = when (appLanguage) {
            AppLanguage.Chinese -> true
            AppLanguage.English -> false
            AppLanguage.System -> context.resources.configuration.locales[0]?.language == "zh"
        }
        val title = when {
            task.status == TaskStatus.completed && task.hosted -> if (chinese) "文章已发布并完成托管核验" else "Article published and hosted"
            task.status == TaskStatus.completed -> if (chinese) "文章发布完成" else "Article published"
            else -> if (chinese) "发布任务失败" else "Publish task failed"
        }
        val body = buildString {
            append(task.title.ifBlank { task.siteName })
            if (task.siteName.isNotBlank() && task.title.isNotBlank()) append(" · ").append(task.siteName)
            task.failure?.takeIf { it.isNotBlank() }?.let { append(" — ").append(it) }
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            task.id.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(R.drawable.kinpage_icon)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager?.notify(task.id.hashCode(), notification)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Publish Tasks",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            manager?.createNotificationChannel(channel)
        }
    }

    private companion object {
        const val CHANNEL_ID = "kinpage_publish_tasks"
    }
}
