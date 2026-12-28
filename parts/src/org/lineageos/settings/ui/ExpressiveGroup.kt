/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lineageos.settings.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape
import com.android.settingslib.spa.framework.theme.SettingsSpace

/** Builder passed to [ExpressiveGroup]; every [item] becomes one segment of the group. */
class ExpressiveGroupScope internal constructor() {
    internal val items = mutableListOf<@Composable () -> Unit>()

    fun item(content: @Composable () -> Unit) {
        items += content
    }
}

/**
 * A titled group of segmented cards: [ExpressiveSectionLabel] above a column of `surfaceContainerHigh`
 * rows (24dp outer corners, 6dp inner corners, 2dp gaps).
 */
@Composable
fun ExpressiveGroup(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    content: ExpressiveGroupScope.() -> Unit,
) {
    val items = ExpressiveGroupScope().apply(content).items
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        if (title.isNotEmpty()) ExpressiveSectionLabel(label = title, count = count)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEachIndexed { index, rowContent ->
                ExpressiveSegment(index = index, count = items.size, content = rowContent)
            }
        }
    }
}

/** Row icon from a drawable resource, tinted with the theme primary accent. */
@Composable
fun ExpressiveIcon(@DrawableRes id: Int) {
    Icon(
        painter = painterResource(id),
        contentDescription = null,
        modifier = Modifier.size(SettingsDimension.itemIconSize),
        tint = MaterialTheme.colorScheme.primary,
    )
}

/** Shared list item: [SegmentedListItem] when clickable, or a matching static [Surface]. */
@Composable
internal fun ExpressiveListItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    overline: (@Composable () -> Unit)? = null,
    supporting: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    headline: @Composable () -> Unit,
) {
    val shapes = currentExpressiveRowShapes()
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    val trailingFrame: (@Composable () -> Unit)? = trailing?.let { t ->
        { ExpressiveTrailingFrame(t) }
    }
    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
            enabled = enabled,
            colors = ListItemDefaults.colors(containerColor = container),
            leadingContent = leading?.let { l -> { l() } },
            trailingContent = trailingFrame,
            overlineContent = overline,
            supportingContent = supporting,
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = ExpressiveRowPadding,
            content = headline,
        )
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { if (!enabled) disabled() }
                .graphicsLayer { alpha = if (enabled) 1f else 0.38f },
            shape = shapes.shape,
            color = container,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 64.dp)
                    .padding(ExpressiveRowPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(SettingsDimension.itemPaddingStart))
                }
                Column(modifier = Modifier.weight(1f)) {
                    overline?.invoke()
                    headline()
                    if (supporting != null) {
                        CompositionLocalProvider(
                            LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { supporting() }
                        }
                    }
                }
                if (trailingFrame != null) {
                    Spacer(Modifier.width(SettingsSpace.small1))
                    trailingFrame()
                }
            }
        }
    }
}

@Composable
private fun ExpressiveTrailingFrame(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .trailingWidthCap()
            .widthIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

internal fun Modifier.trailingWidthCap(): Modifier = layout { measurable, constraints ->
    val capped = if (constraints.hasBoundedWidth) {
        constraints.copy(maxWidth = maxOf(constraints.minWidth, constraints.maxWidth / 2))
    } else {
        constraints
    }
    val placeable = measurable.measure(capped)
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Base row: `surfaceContainerHigh` segment, optional leading icon, title + summary, trailing slot. */
@Composable
fun ExpressiveRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ExpressiveListItem(
        modifier = modifier,
        enabled = enabled,
        onClick = onClick,
        leading = leading ?: icon?.let { vector ->
            {
                Icon(
                    imageVector = vector,
                    contentDescription = null,
                    modifier = Modifier.size(SettingsDimension.itemIconSize),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
        supporting = summary?.takeIf { it.isNotEmpty() }?.let { text ->
            { Text(text = text, style = MaterialTheme.typography.bodySmall) }
        },
        trailing = trailing,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

/** Navigation row: [ExpressiveRow] with a trailing chevron, or a [chip] when supplied. */
@Composable
fun ExpressiveNavRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    chip: String? = null,
    chipTone: ExpressiveTone = ExpressiveTone.Neutral,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    ExpressiveRow(
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        onClick = onClick,
        trailing = {
            if (chip != null) {
                ExpressiveStatusChip(chip, chipTone)
            } else if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

/** Small pill used for status values ("On", "Gaming", "Default"). */
@Composable
fun ExpressiveStatusChip(
    text: String,
    tone: ExpressiveTone = ExpressiveTone.Neutral,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (tone) {
        ExpressiveTone.Positive -> scheme.primaryContainer to scheme.onPrimaryContainer
        ExpressiveTone.Warning -> scheme.secondaryContainer to scheme.onSecondaryContainer
        ExpressiveTone.Negative -> scheme.errorContainer to scheme.onErrorContainer
        ExpressiveTone.Neutral -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = SettingsShape.CornerFull,
        color = container,
        contentColor = content,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
