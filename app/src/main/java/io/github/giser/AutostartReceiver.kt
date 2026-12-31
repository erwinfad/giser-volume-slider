package io.github.giser

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AutostartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> "HP menyala"
            Intent.ACTION_MY_PACKAGE_REPLACED -> "aplikasi diperbarui"
            else -> return
        }
        val store = Store(context)
        if (store.enabled && store.autostart) StripService.start(context, reason)
    }
}
