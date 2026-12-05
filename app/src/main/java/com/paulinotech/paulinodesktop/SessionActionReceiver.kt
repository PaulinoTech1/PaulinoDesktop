package com.paulinotech.paulinodesktop

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SessionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val launch = SessionGate.stamp(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        when (intent.action) {
            SessionActions.COMMANDS -> launch.putExtra("session", "commands")
            SessionActions.FILES -> launch.putExtra("session", "files")
            SessionActions.NOTES -> launch.putExtra("session", "notes")
            SessionActions.WORKSPACE -> launch
                .putExtra("session", "workspace")
                .putExtra(SessionActions.EXTRA_INDEX, intent.getIntExtra(SessionActions.EXTRA_INDEX, 0))
            else -> return
        }
        context.startActivity(launch)
    }
}
