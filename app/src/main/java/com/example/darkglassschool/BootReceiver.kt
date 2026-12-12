package com.example.darkglassschool

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SchoolWidgetProvider.updateAll(context)
    }
}
