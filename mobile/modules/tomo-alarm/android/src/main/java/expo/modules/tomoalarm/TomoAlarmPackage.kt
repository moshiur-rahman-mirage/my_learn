package expo.modules.tomoalarm

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import expo.modules.core.interfaces.Package
import expo.modules.core.interfaces.ReactActivityLifecycleListener
import java.lang.ref.WeakReference

/**
 * Hooks the app's main activity (found by Expo autolinking through this *Package class) so that,
 * while a morning session is on, it opens over the lock screen and turns the screen on. This has to
 * happen in onCreate / onNewIntent, before JavaScript runs: otherwise the alarm's full-screen
 * intent would start the app hidden behind the lock screen.
 */
class TomoAlarmPackage : Package {
  override fun createReactActivityLifecycleListeners(activityContext: Context?): List<ReactActivityLifecycleListener> =
    listOf(Listener())

  private class Listener : ReactActivityLifecycleListener {
    private var activity: WeakReference<Activity>? = null

    private fun sync(activity: Activity) {
      this.activity = WeakReference(activity)
      val on = AlarmStore.prefs(activity).getBoolean(AlarmStore.SESSION_ACTIVE, false)
      TomoAlarmModule.applyLockScreenFlags(activity, on)
    }

    override fun onCreate(activity: Activity, savedInstanceState: Bundle?) = sync(activity)

    override fun onResume(activity: Activity) = sync(activity)

    override fun onNewIntent(intent: Intent): Boolean {
      if (intent.getBooleanExtra(AlarmScheduler.EXTRA_FROM_ALARM, false)) activity?.get()?.let { sync(it) }
      return false
    }
  }
}
