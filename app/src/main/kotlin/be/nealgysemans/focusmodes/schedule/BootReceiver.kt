package be.nealgysemans.focusmodes.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import be.nealgysemans.focusmodes.di.AppGraph
import java.util.TimeZone

/**
 * Re-establishes state after a reboot.
 *
 * Two things are lost across a reboot: every armed alarm, and any belief the
 * system had about our rules' condition state. So this does not try to replay
 * anything — it calls `ModeEngine.reconcile()`, which recomputes the desired mode
 * from the clock and converges, then re-arms the next boundary.
 *
 * Also handles `ACTION_MY_PACKAGE_REPLACED` (an app update wipes armed alarms too),
 * plus `ACTION_TIME_CHANGED` (`TIME_SET`) and `ACTION_TIMEZONE_CHANGED` (manual clock
 * edits and travel across timezones invalidate the armed `RTC_WAKEUP` instant and can
 * move the device into or out of a scheduled window).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        Log.d(TAG, "reconciling after ${intent.action}")
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            // In a warm process this broadcast can run before ActivityThread processes its
            // async UPDATE_TIME_ZONE IPC; clear the cached default so ZoneId.systemDefault()
            // reloads the new system zone immediately before reconcile runs.
            TimeZone.setDefault(null)
        }
        // goAsync so the reconcile — which reads SQLite and DataStore and talks to
        // NotificationManager — can finish off the main thread while the process is
        // still held alive. reconcileAsync re-arms the next boundary itself, which is
        // the other half of what a reboot destroyed.
        val pending = goAsync()
        AppGraph.from(context).reconcileAsync { pending.finish() }
    }

    private companion object {
        const val TAG = "BootReceiver"
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
