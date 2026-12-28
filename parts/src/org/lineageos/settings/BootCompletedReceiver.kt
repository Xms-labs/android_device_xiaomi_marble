/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.util.Log
import android.view.Display
import android.view.Display.HdrCapabilities
import org.lineageos.settings.charge.ChargeBoostUtils
import org.lineageos.settings.perfmon.PerfMonUtils
import org.lineageos.settings.thermal.ThermalUtils

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> handleLockedBootCompleted(context)
            Intent.ACTION_BOOT_COMPLETED -> Unit
        }
    }

    private fun handleLockedBootCompleted(context: Context) {
        runCatching {
            ThermalUtils.getInstance(context).startService()
            ChargeBoostUtils.startService(context)
            PerfMonUtils.getInstance(context).startServiceIfEnabled()
            overrideHdrTypes(context)
        }.onFailure { e ->
            Log.e(TAG, "Error during locked boot completed processing", e)
        }
    }

    private fun overrideHdrTypes(context: Context) {
        runCatching {
            val dm = context.getSystemService(DisplayManager::class.java) ?: return
            dm.overrideHdrTypes(
                Display.DEFAULT_DISPLAY,
                intArrayOf(
                    HdrCapabilities.HDR_TYPE_DOLBY_VISION,
                    HdrCapabilities.HDR_TYPE_HDR10,
                    HdrCapabilities.HDR_TYPE_HLG,
                    HdrCapabilities.HDR_TYPE_HDR10_PLUS,
                ),
            )
        }.onFailure { e ->
            Log.e(TAG, "Error overriding HDR types", e)
        }
    }

    companion object {
        private const val TAG = "XiaomiParts"
    }
}
