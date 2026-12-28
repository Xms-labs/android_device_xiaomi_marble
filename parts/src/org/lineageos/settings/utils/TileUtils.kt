/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.utils

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.widget.Toast
import org.lineageos.settings.R

object TileUtils {
    fun requestAddTileService(
        context: Context,
        tileServiceClass: Class<*>,
        labelResId: Int,
        iconResId: Int,
    ) {
        val componentName = ComponentName(context, tileServiceClass)
        val label = context.getString(labelResId)
        val icon = Icon.createWithResource(context, iconResId)
        val sbm = context.getSystemService(StatusBarManager::class.java) ?: return

        sbm.requestAddTileService(
            componentName,
            label,
            icon,
            context.mainExecutor,
        ) { result ->
            val msgRes = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.tile_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> R.string.tile_not_added
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> R.string.tile_already_added
                else -> return@requestAddTileService
            }
            Toast.makeText(context, msgRes, Toast.LENGTH_SHORT).show()
        }
    }
}
