package com.sanjeev.aisha.code.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sanjeev.aisha.code.data.receiver.TermuxOpenReceiver as CoreOpenReceiver

/**
 * Direct com.sanjeev.aisha.code.app.TermuxOpenReceiver implementation for shell scripts
 * (e.g., xdg-open, termux-open) targeting explicit component com.sanjeev.aisha.code.app.TermuxOpenReceiver.
 */
class TermuxOpenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        CoreOpenReceiver.handleOpen(context, intent)
    }
}
