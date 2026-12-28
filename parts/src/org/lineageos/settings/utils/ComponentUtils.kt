/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object ComponentUtils {
    fun toggleComponent(context: Context, componentClass: Class<*>, enable: Boolean) {
        val componentName = ComponentName(context, componentClass)
        val pm = context.packageManager
        val newState = if (enable) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (pm.getComponentEnabledSetting(componentName) != newState) {
            pm.setComponentEnabledSetting(componentName, newState, PackageManager.DONT_KILL_APP)
        }
    }
}
