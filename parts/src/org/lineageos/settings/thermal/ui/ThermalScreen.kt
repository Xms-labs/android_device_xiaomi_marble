/*
 * SPDX-FileCopyrightText: 2025 Paranoid Android
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.thermal.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.lineageos.settings.R
import org.lineageos.settings.thermal.ThermalUtils.ThermalState
import org.lineageos.settings.thermal.ThermalViewModel
import org.lineageos.settings.thermal.model.AppThermalState
import org.lineageos.settings.ui.ExpressiveConfirmDialog
import org.lineageos.settings.ui.ExpressiveEmptyState
import org.lineageos.settings.ui.ExpressiveLoadingState
import org.lineageos.settings.ui.ExpressiveOptionSheet
import org.lineageos.settings.ui.ExpressiveScaffold
import org.lineageos.settings.ui.ExpressiveSearchBar
import org.lineageos.settings.ui.ExpressiveSectionLabel
import org.lineageos.settings.ui.ExpressiveSegment

/**
 * Auto-active per-app thermal profile screen using the Auriya M3 Expressive stacked sheet UI.
 */
@Composable
fun ThermalScreen(
    viewModel: ThermalViewModel,
    onBackPressed: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current
    var showResetDialog by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<AppThermalState?>(null) }

    val filteredApps = remember(uiState.apps, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) {
            uiState.apps
        } else {
            uiState.apps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    val (activeApps, defaultApps) = remember(filteredApps) {
        filteredApps.partition { it.currentState != ThermalState.DEFAULT }
    }

    ExpressiveScaffold(
        title = stringResource(R.string.thermal_title),
        subtitle = stringResource(R.string.thermal_summary),
        onBack = onBackPressed,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            ExpressiveSearchBar(
                query = uiState.searchQuery,
                onQueryChange = viewModel::updateSearchQuery,
                placeholder = stringResource(R.string.thermal_search_hint),
                actionIcon = Icons.Rounded.Refresh,
                actionContentDescription = stringResource(R.string.thermal_reset),
                actionEnabled = uiState.apps.isNotEmpty(),
                onActionClick = { showResetDialog = true },
            )

            when {
                uiState.isLoading -> {
                    ExpressiveLoadingState(message = stringResource(R.string.thermal_loading))
                }
                uiState.error != null -> {
                    ExpressiveEmptyState(
                        title = uiState.error ?: "Error",
                        isError = true,
                    )
                }
                filteredApps.isEmpty() -> {
                    ExpressiveEmptyState(
                        title = "No apps found",
                        subtitle = if (uiState.searchQuery.isNotBlank()) {
                            "Try a different search query"
                        } else {
                            "Install apps to customize per-app thermal profiles"
                        },
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (activeApps.isNotEmpty()) {
                            item(key = "header_active", contentType = "section_header") {
                                ExpressiveSectionLabel(
                                    label = stringResource(R.string.thermal_section_active),
                                    count = activeApps.size,
                                )
                            }
                            itemsIndexed(
                                items = activeApps,
                                key = { _, app -> "active_${app.packageName}" },
                                contentType = { _, _ -> "app_row" },
                            ) { index, app ->
                                ExpressiveSegment(index = index, count = activeApps.size) {
                                    AppThermalItem(
                                        app = app,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedApp = app
                                        },
                                    )
                                }
                            }
                        }

                        if (defaultApps.isNotEmpty()) {
                            item(key = "header_default", contentType = "section_header") {
                                if (activeApps.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                                ExpressiveSectionLabel(
                                    label = stringResource(R.string.thermal_section_default),
                                    count = defaultApps.size,
                                )
                            }
                            itemsIndexed(
                                items = defaultApps,
                                key = { _, app -> "default_${app.packageName}" },
                                contentType = { _, _ -> "app_row" },
                            ) { index, app ->
                                ExpressiveSegment(index = index, count = defaultApps.size) {
                                    AppThermalItem(
                                        app = app,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedApp = app
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        ExpressiveOptionSheet(
            title = app.label,
            subtitle = app.packageName,
            options = ThermalState.entries,
            selectedOption = app.currentState,
            optionLabel = { state -> stringResource(state.label) },
            onSelect = { newState ->
                viewModel.updateAppThermalState(app.packageName, newState)
            },
            onDismiss = { selectedApp = null },
        )
    }

    if (showResetDialog) {
        ExpressiveConfirmDialog(
            title = stringResource(R.string.thermal_reset),
            message = stringResource(R.string.thermal_reset_message),
            confirmText = stringResource(android.R.string.ok),
            destructive = true,
            onConfirm = { viewModel.resetProfiles() },
            onDismiss = { showResetDialog = false },
        )
    }
}
