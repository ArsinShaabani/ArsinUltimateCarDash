package ir.arsin.ultimatecardash.system

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Device Admin / Device Owner receiver enabling true dedicated automotive Kiosk Lock
 * (Lock Task Mode, boot auto-start, and safe background app suspension).
 */
class CarDeviceAdminReceiver : DeviceAdminReceiver() {
    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, CarDeviceAdminReceiver::class.java)
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }
}
