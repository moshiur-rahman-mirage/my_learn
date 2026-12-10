package com.mylearn.tracker.alarm

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Uninstall protection for the wake-up alarm: while Tomo is an active device admin, Android refuses
 * to uninstall it until the admin is switched off (Settings → Security → Device admin apps). It asks
 * for no policies and controls nothing on the phone.
 */
class TomoAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        "Turning this off lets Tomo be uninstalled, and your morning study alarm with it."

    override fun onEnabled(context: Context, intent: Intent) = WakeAlarmNative.notifyChanged()

    override fun onDisabled(context: Context, intent: Intent) = WakeAlarmNative.notifyChanged()

    companion object {
        fun component(context: Context) = ComponentName(context, TomoAdminReceiver::class.java)

        fun isActive(context: Context): Boolean =
            (context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager).isAdminActive(component(context))
    }
}
