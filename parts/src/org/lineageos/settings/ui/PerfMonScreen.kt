/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: Project Infinity X
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.lineageos.settings.R
import org.lineageos.settings.perfmon.PerfMonConfigSnapshot
import org.lineageos.settings.perfmon.PerfMonHardwareMonitors
import org.lineageos.settings.perfmon.PerfMonStatsSnapshot
import org.lineageos.settings.perfmon.PerfMonTileService
import org.lineageos.settings.perfmon.PerfMonUtils
import org.lineageos.settings.utils.TileUtils

private const val DEFAULT_ALPHA = 0.70f
private const val DEFAULT_TEXT_SIZE = 13f

@Composable
fun PerfMonScreen(onBackPressed: () -> Unit) {
    val context = LocalContext.current
    val utils = remember { PerfMonUtils.getInstance(context) }

    var isEnabled by remember { mutableStateOf(utils.isEnabled) }
    var alpha by remember { mutableFloatStateOf(utils.overlayAlpha) }
    var textSize by remember { mutableFloatStateOf(utils.textSizeSp) }
    var showCompact by remember { mutableStateOf(utils.showCompact) }
    var showFps by remember { mutableStateOf(utils.showFps) }
    var showCpuUsage by remember { mutableStateOf(utils.showCpuUsage) }
    var showCpuTemp by remember { mutableStateOf(utils.showCpuTemp) }
    var showCpuClusters by remember { mutableStateOf(utils.showCpuClusters) }
    var showGpuUsage by remember { mutableStateOf(utils.showGpuUsage) }
    var showGpuTemp by remember { mutableStateOf(utils.showGpuTemp) }
    var showGpuSpeed by remember { mutableStateOf(utils.showGpuSpeed) }
    var showRam by remember { mutableStateOf(utils.showRam) }
    var touchPassthrough by remember { mutableStateOf(utils.touchPassthrough) }

    val previewConfig = PerfMonConfigSnapshot(
        alpha = alpha,
        textSize = textSize,
        showFps = showFps,
        showCpuUsage = showCpuUsage,
        showCpuTemp = showCpuTemp,
        showCpuClusters = showCpuClusters,
        showGpuUsage = showGpuUsage,
        showGpuTemp = showGpuTemp,
        showGpuSpeed = showGpuSpeed,
        showRam = showRam,
        showCompact = showCompact,
        touchPassthrough = touchPassthrough,
    )

    val latestConfig by rememberUpdatedState(previewConfig)
    var previewStats by remember {
        mutableStateOf(
            PerfMonStatsSnapshot(
                fps = "120",
                cpuTotal = "24%",
                cpuTemp = "41.2°C",
                gpuUsage = "18%",
                gpuTemp = "39.5°C",
                gpuSpeed = "415MHz",
                ramUsage = "5120MB",
            ),
        )
    }

    // Poll real hardware metrics on IO dispatcher for the live preview card.
    LaunchedEffect(Unit) {
        while (isActive) {
            val cfg = latestConfig
            val polled = withContext(Dispatchers.IO) {
                PerfMonStatsSnapshot(
                    fps = if (cfg.showFps) PerfMonHardwareMonitors.readFps() else "N/A",
                    cpuTotal = if (cfg.showCpuUsage) PerfMonHardwareMonitors.readCpuUsage() else "N/A",
                    cpuTemp = if (cfg.showCpuUsage && cfg.showCpuTemp) {
                        PerfMonHardwareMonitors.readCpuTemp()
                    } else {
                        "N/A"
                    },
                    cpuClusters = if (cfg.showCpuUsage && cfg.showCpuClusters && !cfg.showCompact) {
                        PerfMonHardwareMonitors.readCpuFrequencies()
                    } else {
                        emptyList()
                    },
                    gpuUsage = if (cfg.showGpuUsage) PerfMonHardwareMonitors.readGpuUsage() else "N/A",
                    gpuTemp = if (cfg.showGpuUsage && cfg.showGpuTemp) {
                        PerfMonHardwareMonitors.readGpuTemp()
                    } else {
                        "N/A"
                    },
                    gpuSpeed = if (cfg.showGpuUsage && cfg.showGpuSpeed && !cfg.showCompact) {
                        "${PerfMonHardwareMonitors.readGpuClock()}MHz"
                    } else {
                        "N/A"
                    },
                    ramUsage = if (cfg.showRam) PerfMonHardwareMonitors.readRamUsage() else "N/A",
                )
            }
            previewStats = polled
            delay(1_000L)
        }
    }

    ExpressiveScaffold(
        title = stringResource(R.string.perfmon_title),
        subtitle = stringResource(R.string.perfmon_summary),
        onBack = onBackPressed,
    ) { padding ->
        ExpressiveScreen(modifier = Modifier.padding(padding)) {
            PerfMonLivePreviewCard(
                stats = previewStats,
                config = previewConfig,
            )

            ExpressiveGroup(title = stringResource(R.string.perfmon_control)) {
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_enable),
                        summaryText = stringResource(R.string.perfmon_enable_summary),
                        isChecked = isEnabled,
                        onChange = {
                            isEnabled = it
                            utils.isEnabled = it
                        },
                    )
                }
                item {
                    ExpressiveRow(
                        title = stringResource(R.string.tile_add),
                        leading = { ExpressiveIcon(R.drawable.ic_perfmon_settings) },
                        onClick = {
                            TileUtils.requestAddTileService(
                                context,
                                PerfMonTileService::class.java,
                                R.string.perfmon_title,
                                R.drawable.ic_perfmon_settings,
                            )
                        },
                    )
                }
            }

            ExpressiveGroup(title = stringResource(R.string.perfmon_appearance)) {
                item {
                    ExpressiveSliderRow(
                        title = stringResource(R.string.perfmon_bg_transparency),
                        value = (alpha * 100).toInt(),
                        valueRange = 10..100,
                        valueLabel = { "$it%" },
                        onValueChange = {
                            alpha = it / 100f
                            utils.overlayAlpha = alpha
                        },
                        onReset = {
                            alpha = DEFAULT_ALPHA
                            utils.overlayAlpha = DEFAULT_ALPHA
                        },
                        resetEnabled = (alpha * 100).toInt() != (DEFAULT_ALPHA * 100).toInt(),
                    )
                }
                item {
                    ExpressiveSliderRow(
                        title = stringResource(R.string.perfmon_text_size),
                        value = textSize.toInt(),
                        valueRange = 10..24,
                        valueLabel = { "${it}sp" },
                        enabled = !showCompact,
                        onValueChange = {
                            textSize = it.toFloat()
                            utils.textSizeSp = textSize
                        },
                        onReset = {
                            textSize = DEFAULT_TEXT_SIZE
                            utils.textSizeSp = DEFAULT_TEXT_SIZE
                        },
                        resetEnabled = textSize.toInt() != DEFAULT_TEXT_SIZE.toInt(),
                    )
                }
            }

            ExpressiveGroup(title = stringResource(R.string.perfmon_metrics)) {
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_compact_mode),
                        summaryText = null,
                        isChecked = showCompact,
                        onChange = { showCompact = it; utils.showCompact = it },
                    )
                }
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_touch_passthrough),
                        summaryText = null,
                        isChecked = touchPassthrough,
                        onChange = { touchPassthrough = it; utils.touchPassthrough = it },
                    )
                }
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_show_fps),
                        summaryText = null,
                        isChecked = showFps,
                        onChange = { showFps = it; utils.showFps = it },
                    )
                }
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_show_cpu),
                        summaryText = null,
                        isChecked = showCpuUsage,
                        onChange = { showCpuUsage = it; utils.showCpuUsage = it },
                    )
                }
                if (showCpuUsage) {
                    item {
                        ExpressiveSwitchRow(
                            titleText = stringResource(R.string.perfmon_show_cpu_temp),
                            summaryText = null,
                            isChecked = showCpuTemp,
                            onChange = { showCpuTemp = it; utils.showCpuTemp = it },
                        )
                    }
                    if (!showCompact) {
                        item {
                            ExpressiveSwitchRow(
                                titleText = stringResource(R.string.perfmon_show_cpu_clusters),
                                summaryText = null,
                                isChecked = showCpuClusters,
                                onChange = { showCpuClusters = it; utils.showCpuClusters = it },
                            )
                        }
                    }
                }
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_show_gpu),
                        summaryText = null,
                        isChecked = showGpuUsage,
                        onChange = { showGpuUsage = it; utils.showGpuUsage = it },
                    )
                }
                if (showGpuUsage) {
                    item {
                        ExpressiveSwitchRow(
                            titleText = stringResource(R.string.perfmon_show_gpu_temp),
                            summaryText = null,
                            isChecked = showGpuTemp,
                            onChange = { showGpuTemp = it; utils.showGpuTemp = it },
                        )
                    }
                    if (!showCompact) {
                        item {
                            ExpressiveSwitchRow(
                                titleText = stringResource(R.string.perfmon_show_gpu_speed),
                                summaryText = null,
                                isChecked = showGpuSpeed,
                                onChange = { showGpuSpeed = it; utils.showGpuSpeed = it },
                            )
                        }
                    }
                }
                item {
                    ExpressiveSwitchRow(
                        titleText = stringResource(R.string.perfmon_show_ram),
                        summaryText = null,
                        isChecked = showRam,
                        onChange = { showRam = it; utils.showRam = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun PerfMonLivePreviewCard(
    stats: PerfMonStatsSnapshot,
    config: PerfMonConfigSnapshot,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        ExpressiveSectionLabel(label = stringResource(R.string.perfmon_live_preview))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            ),
                        ),
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                PerfMonOverlayContent(
                    stats = stats,
                    config = config,
                )
            }
        }
    }
}
