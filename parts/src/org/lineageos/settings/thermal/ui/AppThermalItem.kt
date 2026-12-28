/*
 * SPDX-FileCopyrightText: 2025 Paranoid Android
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.thermal.ui

import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.lineageos.settings.thermal.ThermalUtils.ThermalState
import org.lineageos.settings.thermal.model.AppThermalState
import org.lineageos.settings.ui.ExpressiveRow
import org.lineageos.settings.ui.ExpressiveStatusChip
import org.lineageos.settings.ui.ExpressiveTone

/** Segmented per-app thermal row styled with Auriya cards and a tonal profile chip. */
@Composable
fun AppThermalItem(
    app: AppThermalState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = when (app.currentState) {
        ThermalState.DEFAULT -> ExpressiveTone.Neutral
        ThermalState.GAMING, ThermalState.BENCHMARK -> ExpressiveTone.Positive
        else -> ExpressiveTone.Warning
    }

    ExpressiveRow(
        title = app.label,
        summary = app.packageName,
        modifier = modifier,
        onClick = onClick,
        leading = {
            AppIcon(
                drawable = app.icon,
                contentDescription = app.label,
                modifier = Modifier.size(40.dp),
            )
        },
        trailing = {
            ExpressiveStatusChip(
                text = stringResource(app.currentState.label),
                tone = tone,
            )
        },
    )
}

@Composable
fun AppIcon(
    drawable: Drawable,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(drawable)
                this.contentDescription = contentDescription
            }
        },
        update = { view ->
            view.setImageDrawable(drawable)
            view.contentDescription = contentDescription
        },
        modifier = modifier,
    )
}
