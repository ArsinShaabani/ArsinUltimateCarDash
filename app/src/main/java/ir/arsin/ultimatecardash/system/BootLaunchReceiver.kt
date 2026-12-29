package ir.arsin.ultimatecardash.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.arsin.ultimatecardash.MainActivity

/**
 * Launches ArsinUltimateCarDash immediately when the Android head unit boots (ACC ON).
 */
class BootLaunchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            val prefs = PrefsStore(context)
            if (prefs.autoStartOnBoot || prefs.kioskLockRequested) {
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                runCatching { context.startActivity(launch) }
            }
        }
    }
}
