/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import org.lineageos.settings.saturation.SaturationUtils

class Startup : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_REBOOT) {
            val appContext = context.applicationContext
            Handler(Looper.getMainLooper()).postDelayed({
                Log.d(TAG, "Applying saved saturation setting...")
                SaturationUtils.restore(appContext)
            }, RESTORE_DELAY_MS)
        }
    }

    companion object {
        private const val TAG = "Startup"
        private const val RESTORE_DELAY_MS = 5_000L
    }
}
