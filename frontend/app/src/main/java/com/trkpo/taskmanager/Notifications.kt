package com.trkpo.taskmanager

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.trkpo.taskmanager.data.database.dao.TeamDao
import com.trkpo.taskmanager.data.database.dao.TeamWithRoleIsAdmin
import com.trkpo.taskmanager.data.network.responses.NotificationResponse
import com.trkpo.taskmanager.data.network.services.NotificationService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

data class InboxItem(val profile: TeamWithRoleIsAdmin, val event: NotificationResponse) {
    val key get() = "${profile.roleId}/${event.id}"
}

fun NotificationResponse.label() = when (type) {
    "task_created" -> R.string.inbox_created
    "task_taken" -> R.string.inbox_taken
    "task_declined" -> R.string.inbox_declined
    "task_completed" -> R.string.inbox_completed
    "task_deleted" -> R.string.inbox_deleted
    else -> R.string.inbox
}

@Singleton
class NotificationInbox @Inject constructor(
    private val teams: TeamDao,
    private val service: NotificationService,
    @ApplicationContext private val context: Context,
) {
    private val mutex = Mutex()
    private val _items = MutableStateFlow<List<InboxItem>>(emptyList())
    val items = _items.asStateFlow()
    private val _failed = MutableStateFlow(false)
    val failed = _failed.asStateFlow()
    val profiles = teams.list()
    private val posted = context.getSharedPreferences("posted_task_notifications", Context.MODE_PRIVATE)
    private val manager = context.getSystemService(NotificationManager::class.java)

    suspend fun refresh() = mutex.withLock {
        val result = mutableListOf<InboxItem>()
        var failed = false
        for (profile in profiles.first()) {
            try {
                val entries = mutableListOf<NotificationResponse>()
                do {
                    val page = service.list(profile.roleId, profile.name, entries.size)
                    entries += page
                } while (page.size == NotificationService.PAGE_SIZE)
                result += entries.distinctBy { it.id }.map { InboxItem(profile, it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
                result += _items.value.filter { it.profile.roleId == profile.roleId }
            }
        }
        _items.value = result
        _failed.value = failed
        val unread = result.filter { !it.event.isRead }
        if (!failed) {
            val active = unread.mapTo(mutableSetOf()) { it.key }
            for (key in posted.all.keys - active) clearAlert(key)
        }
        if (!manager.areNotificationsEnabled()) return@withLock
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return@withLock
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.inbox), NotificationManager.IMPORTANCE_DEFAULT))
            if (manager.getNotificationChannel(CHANNEL).importance == NotificationManager.IMPORTANCE_NONE) return@withLock
        }
        val intent = Intent(context, MainActivity::class.java).setAction(OPEN_INBOX)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        for (item in unread) {
            if (posted.contains(item.key)) continue
            val alert = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_inbox)
                .setContentTitle(context.getString(item.event.label()))
                .setContentText(item.event.taskTitle)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            try {
                manager.notify(item.key, 0, alert)
                posted.edit().putBoolean(item.key, true).apply()
            } catch (_: SecurityException) {
                break
            }
        }
    }

    suspend fun read(item: InboxItem) = mutex.withLock {
        if (_items.value.none { it.key == item.key && !it.event.isRead }) return@withLock
        try {
            service.markAsRead(item.profile.roleId, item.profile.name, item.event.id)
            _items.value = _items.value.map {
                if (it.key == item.key) it.copy(event = it.event.copy(isRead = true)) else it
            }
            clearAlert(item.key)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _failed.value = true
        }
    }

    private fun clearAlert(key: String) {
        manager.cancel(key, 0)
        posted.edit().remove(key).apply()
    }

    companion object {
        const val OPEN_INBOX = "com.trkpo.taskmanager.OPEN_INBOX"
        private const val CHANNEL = "task_events"
    }
}
