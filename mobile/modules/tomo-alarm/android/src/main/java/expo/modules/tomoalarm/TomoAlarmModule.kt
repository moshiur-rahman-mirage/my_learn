package expo.modules.tomoalarm

import android.app.Activity
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.lang.ref.WeakReference

/**
 * The wake-up study alarm (JavaScript side: modules/tomo-alarm/index.ts). The schedule and the
 * morning's session live in AlarmStore, so the alarm rings, re-rings and survives reboots without
 * the app running; the app reads that state, quiets the ring when reading starts and keeps pushing
 * the next "ring again" forward while the reader is awake (a dead man's switch).
 */
class TomoAlarmModule : Module() {
  private val context: Context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  override fun definition() = ModuleDefinition {
    Name("TomoAlarm")
    Events("onChange")

    OnCreate { instance = WeakReference(this@TomoAlarmModule) }
    OnDestroy { if (instance?.get() === this@TomoAlarmModule) instance = null }

    Function("configure") { cfg: Map<String, Any?> ->
      val p = AlarmStore.prefs(context)
      val e = p.edit()
      fun num(key: String) = (cfg[key] as? Number)
      e.putBoolean(AlarmStore.ENABLED, cfg["enabled"] == true)
      num("hour")?.let { e.putInt(AlarmStore.HOUR, it.toInt()) }
      num("minute")?.let { e.putInt(AlarmStore.MINUTE, it.toInt()) }
      num("daysMask")?.let { e.putInt(AlarmStore.DAYS, it.toInt()) }
      num("recheckMs")?.let { e.putLong(AlarmStore.RECHECK_MS, it.toLong()) }
      num("maxRings")?.let { e.putInt(AlarmStore.MAX_RINGS, it.toInt()) }
      num("ringMs")?.let { e.putLong(AlarmStore.RING_MS, it.toLong()) }
      num("rampMs")?.let { e.putLong(AlarmStore.RAMP_MS, it.toLong()) }
      (cfg["vibrate"] as? Boolean)?.let { e.putBoolean(AlarmStore.VIBRATE, it) }
      val skip = cfg["skipDate"] as? String
      if (skip.isNullOrBlank()) e.remove(AlarmStore.SKIP_DATE) else e.putString(AlarmStore.SKIP_DATE, skip)
      e.commit()
      AlarmRingService.ensureChannels(context)
      AlarmScheduler.scheduleMain(context)?.toDouble()
    }

    Function("getState") {
      val p = AlarmStore.prefs(context)
      mapOf(
        "sessionActive" to p.getBoolean(AlarmStore.SESSION_ACTIVE, false),
        "test" to p.getBoolean(AlarmStore.SESSION_TEST, false),
        "day" to p.getString(AlarmStore.SESSION_DAY, null),
        "ringing" to p.getBoolean(AlarmStore.RINGING, false),
        "reading" to p.getBoolean(AlarmStore.READING, false),
        "ringCount" to p.getInt(AlarmStore.RING_COUNT, 0),
        "maxRings" to p.getInt(AlarmStore.MAX_RINGS, 6),
        "activeMs" to p.getLong(AlarmStore.ACTIVE_MS, 0).toDouble(),
        "itemId" to p.getLong(AlarmStore.ITEM_ID, -1).toDouble(),
        "reringAt" to p.getLong(AlarmStore.RERING_AT, 0).toDouble(),
        "nextAt" to p.getLong(AlarmStore.NEXT_AT, 0).toDouble(),
        "recheckMs" to p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L).toDouble(),
      )
    }

    /** "Start reading": the sound stops, the session goes on; it rings again unless kept alive. */
    Function("startReading") {
      val p = AlarmStore.prefs(context)
      if (!p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) return@Function false
      p.edit().putBoolean(AlarmStore.READING, true).apply()
      // a plain re-ring (also during a test: the TEST action would start the test over)
      AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + p.getLong(AlarmStore.RECHECK_MS, 5 * 60_000L))
      AlarmRingService.stop(context)
      true
    }

    /** The reader is awake: move the next ring to `delayMs` from now. */
    Function("keepAlive") { delayMs: Double ->
      val p = AlarmStore.prefs(context)
      if (!p.getBoolean(AlarmStore.SESSION_ACTIVE, false)) return@Function false
      AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + delayMs.toLong())
      true
    }

    Function("saveProgress") { activeMs: Double, itemId: Double ->
      AlarmStore.prefs(context).edit().putLong(AlarmStore.ACTIVE_MS, activeMs.toLong()).putLong(AlarmStore.ITEM_ID, itemId.toLong()).apply()
    }

    /** Ends the morning: "done" (read long enough) or "skipped" (emergency exit). */
    Function("finishSession") { outcome: String ->
      AlarmScheduler.cancelRering(context)
      AlarmRingService.stop(context)
      AlarmStore.endSession(context, outcome)
      // the lock-screen flag stays until the result screen is left (setShowOverLockScreen(false)):
      // cleared here, "You're up" would vanish behind the lock screen at once
      notifyChanged()
    }

    Function("testAlarm") { delayMs: Double ->
      val p = AlarmStore.prefs(context)
      if (p.getBoolean(AlarmStore.SESSION_ACTIVE, false) && !p.getBoolean(AlarmStore.SESSION_TEST, false)) return@Function false
      AlarmRingService.stop(context)
      AlarmStore.endSession(context, null)
      AlarmScheduler.scheduleRering(context, System.currentTimeMillis() + delayMs.toLong(), test = true)
      true
    }

    /** Mornings that ended while the app was closed (gave up), for the app's history. */
    Function("drainOutcomes") {
      val p = AlarmStore.prefs(context)
      val list = p.getString(AlarmStore.OUTCOMES, "")!!.split(';').filter { it.contains('=') }.map {
        val (day, outcome) = it.split('=', limit = 2)
        mapOf("day" to day, "outcome" to outcome)
      }
      p.edit().remove(AlarmStore.OUTCOMES).apply()
      list
    }

    Function("canScheduleExact") { AlarmScheduler.canScheduleExact(context) }

    Function("openExactAlarmSettings") {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        openSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
      }
    }

    Function("canUseFullScreenIntent") {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) true
      else (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).canUseFullScreenIntent()
    }

    Function("openFullScreenIntentSettings") {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        openSettings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}")))
      }
    }

    Function("setShowOverLockScreen") { on: Boolean -> showOverLockScreen(on) }

    Function("isUninstallProtected") { TomoAdminReceiver.isActive(context) }

    /** Opens Android's own "Activate device admin app" screen; the answer arrives as onChange. */
    Function("requestUninstallProtection") {
      val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, TomoAdminReceiver.component(context))
        .putExtra(
          DevicePolicyManager.EXTRA_ADD_EXPLANATION,
          "While this is on, Tomo can't be uninstalled, so the morning study alarm can't be removed half asleep. To uninstall later, turn it off in Tomo (Morning alarm) or in Settings → Security → Device admin apps.",
        )
      val activity = appContext.currentActivity
      if (activity != null) activity.startActivity(intent) else context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Function("removeUninstallProtection") {
      val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
      if (TomoAdminReceiver.isActive(context)) dpm.removeActiveAdmin(TomoAdminReceiver.component(context))
    }
  }

  private fun openSettings(intent: Intent) {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
  }

  private fun showOverLockScreen(on: Boolean) {
    val activity = appContext.currentActivity ?: return
    activity.runOnUiThread { applyLockScreenFlags(activity, on) }
  }

  companion object {
    @Volatile private var instance: WeakReference<TomoAlarmModule>? = null

    /** Tells the app the alarm state changed (a ring began or ended), if it is running. */
    fun notifyChanged() {
      try { instance?.get()?.sendEvent("onChange", mapOf<String, Any>()) } catch (_: Exception) {}
    }

    /** Shows the app over the lock screen and turns the screen on, for the morning's session. */
    fun applyLockScreenFlags(activity: Activity, on: Boolean) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        activity.setShowWhenLocked(on)
        activity.setTurnScreenOn(on)
      } else {
        @Suppress("DEPRECATION")
        val flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        if (on) activity.window.addFlags(flags) else activity.window.clearFlags(flags)
      }
    }
  }
}
