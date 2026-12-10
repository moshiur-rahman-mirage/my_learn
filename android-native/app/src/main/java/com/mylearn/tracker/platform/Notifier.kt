package com.mylearn.tracker.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mylearn.tracker.MainActivity
import com.mylearn.tracker.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** One local notification that is due at [at] (epoch ms). */
data class Reminder(
    val id: Int,
    val at: Long,
    val type: String,
    val channel: String,
    val title: String,
    val body: String,
    /** the Short Read topic a tap opens; null opens the app */
    val itemId: Long? = null
)

/**
 * Local notifications for the reminders (expo-notifications in the RN app): an AlarmManager alarm per reminder, kept in
 * a small file so [BootReceiver] can set them again after a restart. Replaced as a set per type, like the RN
 * "cancel every scheduled notification of this type, then schedule the new ones".
 */
object Notifier {
    const val DAILY_CHANNEL = "daily-short-read"
    const val BACKUP_CHANNEL = "backup-reminder"
    const val DAILY_TYPE = "daily-short-read"
    const val BACKUP_TYPE = "backup-reminder"
    private const val COLOR = 0xFF167C69.toInt()
    private const val PREFS = "reminders"
    private const val KEY = "scheduled"
    const val EXTRA_ROUTE = "open_route"

    private val opened = MutableStateFlow<String?>(null)

    /** A route a notification tap asked for; the shell opens it and calls [consumeOpen]. */
    val pendingOpen: StateFlow<String?> = opened

    fun requestOpen(route: String) {
        opened.value = route
    }

    fun consumeOpen() {
        opened.value = null
    }

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(DAILY_CHANNEL, "Daily Short Read", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A daily reminder to read an unread topic."
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(BACKUP_CHANNEL, "Backup reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A gentle reminder to save a full snapshot."
            }
        )
    }

    fun canNotify(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    // --- the stored set --------------------------------------------------------------------------------------

    @Synchronized
    private fun load(context: Context): List<Reminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                Reminder(
                    o.getInt("id"),
                    o.getLong("at"),
                    o.getString("type"),
                    o.getString("channel"),
                    o.getString("title"),
                    o.getString("body"),
                    if (o.has("itemId")) o.getLong("itemId") else null
                )
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    private fun store(context: Context, list: List<Reminder>) {
        val a = JSONArray()
        for (r in list) {
            a.put(
                JSONObject().put("id", r.id).put("at", r.at).put("type", r.type).put("channel", r.channel)
                    .put("title", r.title).put("body", r.body).apply { r.itemId?.let { put("itemId", it) } }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    // --- alarms ----------------------------------------------------------------------------------------------

    private fun pending(context: Context, r: Reminder): PendingIntent = PendingIntent.getBroadcast(
        context,
        r.id,
        Intent(context, ReminderReceiver::class.java).setAction("com.mylearn.tracker.REMINDER.${r.id}").putExtra("id", r.id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun arm(context: Context, r: Reminder) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val p = pending(context, r)
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, p)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, p)
        }
    }

    private fun disarm(context: Context, r: Reminder) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, r))
    }

    /** Replaces every reminder of [type] with [next] (an empty list just cancels them). */
    @Synchronized
    fun replace(context: Context, type: String, next: List<Reminder>) {
        val all = load(context)
        all.filter { it.type == type }.forEach { disarm(context, it) }
        val now = System.currentTimeMillis()
        val keep = next.filter { it.at > now }
        keep.forEach { arm(context, it) }
        store(context, all.filter { it.type != type } + keep)
    }

    /** After a restart (alarms don't survive one): set the stored reminders again, dropping any that passed. */
    @Synchronized
    fun rearm(context: Context) {
        val now = System.currentTimeMillis()
        val live = load(context).filter { it.at > now }
        live.forEach { arm(context, it) }
        store(context, live)
    }

    /** Posts the reminder with this id and forgets it. */
    @Synchronized
    fun fire(context: Context, id: Int) {
        val all = load(context)
        val r = all.firstOrNull { it.id == id } ?: return
        store(context, all.filter { it.id != id })
        if (!canNotify(context)) return
        ensureChannels(context)
        val open = Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        r.itemId?.let { open.putExtra(EXTRA_ROUTE, com.mylearn.tracker.ui.nav.Routes.read(it)) }
        val tap = PendingIntent.getActivity(context, r.id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, r.channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(COLOR)
            .setContentTitle(r.title)
            .setContentText(r.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(r.body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(r.id, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifier.fire(context, intent.getIntExtra("id", -1))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Notifier.rearm(context)
        }
    }
}
