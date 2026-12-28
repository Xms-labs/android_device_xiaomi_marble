/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lineageos.settings.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.framework.theme.SettingsRadius
import com.android.settingslib.spa.framework.theme.SettingsShape
import com.android.settingslib.spa.framework.theme.SettingsTheme

/** Semantic colour roles for [ExpressiveStatusChip]. Mapped onto theme roles, never hard-coded. */
enum class ExpressiveTone { Positive, Warning, Negative, Neutral }

/**
 * Theme for every Expressive screen: SettingsTheme (SPA dynamic colours, typography, shapes)
 * wrapped in [MaterialExpressiveTheme] with the expressive [MotionScheme].
 */
@Composable
fun ExpressiveTheme(content: @Composable () -> Unit) {
    SettingsTheme {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            shapes = MaterialTheme.shapes,
            typography = MaterialTheme.typography,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

/** Pill buttons with an explicit pressed shape. */
@Composable
fun expressiveButtonShapes(): ButtonShapes = ButtonDefaults.shapes(
    shape = SettingsShape.CornerFull,
    pressedShape = RoundedCornerShape(SettingsRadius.large2),
)

/** Shapes for the row currently being drawn by an [ExpressiveGroup]; null outside of a group. */
internal val LocalExpressiveRowShapes = compositionLocalOf<ListItemShapes?> { null }

/** Segmented shapes of the enclosing group row, or a standalone (all outer corners) row. */
@Composable
internal fun currentExpressiveRowShapes(): ListItemShapes =
    LocalExpressiveRowShapes.current ?: expressiveRowShapes(index = 0, count = 1)

/**
 * Corner roles shared by every Expressive container: 24dp outer corners, 6dp inner corners
 * (Auriya stacked-card rhythm).
 */
object ExpressiveCorners {
    private val outer = 24.dp
    private val inner = 6.dp

    val single = RoundedCornerShape(outer)
    val first = RoundedCornerShape(
        topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner,
    )
    val middle = RoundedCornerShape(inner)
    val last = RoundedCornerShape(
        topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer,
    )
}

internal val ExpressiveRowPadding = PaddingValues(
    horizontal = 18.dp,
    vertical = 14.dp,
)

/** Shapes for row [index] of [count], with 24dp / 6dp corners. */
@Composable
fun expressiveRowShapes(index: Int, count: Int): ListItemShapes {
    val resting = when {
        count <= 1 -> ExpressiveCorners.single
        index == 0 -> ExpressiveCorners.first
        index == count - 1 -> ExpressiveCorners.last
        else -> ExpressiveCorners.middle
    }
    return ListItemDefaults.shapes(
        shape = resting,
        selectedShape = resting,
        pressedShape = ExpressiveCorners.single,
        focusedShape = resting,
        hoveredShape = resting,
    )
}

/** Gives the rows inside [content] the segment shapes of row [index] of [count]. */
@Composable
fun ExpressiveSegment(index: Int, count: Int, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalExpressiveRowShapes provides expressiveRowShapes(index = index, count = count),
    ) { content() }
}
