/*
 * SPDX-FileCopyrightText: Project Infinity X
 * SPDX-FileCopyrightText: Xms-labs feat EriPrjkt
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.StateFlow
import org.lineageos.settings.perfmon.PerfMonConfigSnapshot
import org.lineageos.settings.perfmon.PerfMonStatsSnapshot

private val OverlayShape = RoundedCornerShape(14.dp)

@Composable
fun PerfMonOverlayContent(
    statsFlow: StateFlow<PerfMonStatsSnapshot>,
    configFlow: StateFlow<PerfMonConfigSnapshot>,
) {
    val stats by statsFlow.collectAsState()
    val config by configFlow.collectAsState()
    PerfMonOverlayContent(stats = stats, config = config)
}

@Composable
fun PerfMonOverlayContent(
    stats: PerfMonStatsSnapshot,
    config: PerfMonConfigSnapshot,
    modifier: Modifier = Modifier,
) {
    if (!config.hasVisibleMetrics()) return

    val context = LocalContext.current
    val monetDark = remember(context) { dynamicDarkColorScheme(context) }

    MaterialTheme(colorScheme = monetDark) {
        val scheme = MaterialTheme.colorScheme
        val backgroundColor = remember(config.alpha, scheme.surfaceContainerLowest) {
            scheme.surfaceContainerLowest.copy(alpha = config.alpha)
        }

        Surface(
            modifier = modifier,
            shape = OverlayShape,
            color = backgroundColor,
            border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                if (config.showCompact) {
                    CompactOverlay(stats, config)
                } else {
                    ExpandedOverlay(stats, config)
                }
            }
        }
    }
}

@Composable
private fun CompactOverlay(
    stats: PerfMonStatsSnapshot,
    config: PerfMonConfigSnapshot,
) {
    val scheme = MaterialTheme.colorScheme

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (config.showFps) {
            MiniItem("FPS", stats.fps, scheme.primary)
        }

        if (config.showCpuUsage) {
            val cpuValue = remember(stats.cpuTotal, stats.cpuTemp, config.showCpuTemp) {
                buildString {
                    append(cleanUsage(stats.cpuTotal))
                    if (config.showCpuTemp) {
                        append(" · ")
                        append(stats.cpuTemp)
                    }
                }
            }
            MiniItem("CPU", cpuValue, scheme.secondary)
        }
    }

    if (config.showGpuUsage || config.showRam) {
        Spacer(Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (config.showGpuUsage) {
                val gpuValue = remember(stats.gpuUsage, stats.gpuTemp, config.showGpuTemp) {
                    buildString {
                        append(cleanUsage(stats.gpuUsage))
                        if (config.showGpuTemp) {
                            append(" · ")
                            append(stats.gpuTemp)
                        }
                    }
                }
                MiniItem("GPU", gpuValue, scheme.tertiary)
            }

            if (config.showRam) {
                MiniItem("RAM", stats.ramUsage, scheme.onSurface)
            }
        }
    }
}

@Composable
private fun ExpandedOverlay(
    stats: PerfMonStatsSnapshot,
    config: PerfMonConfigSnapshot,
) {
    val scheme = MaterialTheme.colorScheme
    val textSize = config.textSize.sp
    val secondarySize = (config.textSize * 0.84f).sp

    if (config.showFps) {
        MetricRow("FPS", stats.fps, scheme.primary, textSize)
    }

    if (config.showCpuUsage) {
        val cpuValue = remember(stats.cpuTotal, stats.cpuTemp, config.showCpuTemp) {
            buildString {
                append(cleanUsage(stats.cpuTotal))
                if (config.showCpuTemp) {
                    append(" | ")
                    append(stats.cpuTemp)
                }
            }
        }
        MetricRow("CPU", cpuValue, scheme.secondary, textSize)

        if (config.showCpuClusters && stats.cpuClusters.isNotEmpty()) {
            CpuClusterSection(
                clusters = stats.cpuClusters,
                color = scheme.secondary.copy(alpha = 0.82f),
                textSize = secondarySize,
            )
        }
    }

    if (config.showGpuUsage) {
        val gpuValue = remember(stats.gpuUsage, stats.gpuTemp, config.showGpuTemp) {
            buildString {
                append(cleanUsage(stats.gpuUsage))
                if (config.showGpuTemp) {
                    append(" | ")
                    append(stats.gpuTemp)
                }
            }
        }
        MetricRow("GPU", gpuValue, scheme.tertiary, textSize)

        if (config.showGpuSpeed) {
            Text(
                text = "clk: ${stats.gpuSpeed.replace(" ", "")}",
                color = scheme.tertiary.copy(alpha = 0.82f),
                fontSize = secondarySize,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 1.dp),
            )
        }
    }

    if (config.showRam) {
        MetricRow("RAM", stats.ramUsage, scheme.onSurface, textSize)
    }
}

@Composable
private fun CpuClusterSection(
    clusters: List<String>,
    color: Color,
    textSize: TextUnit,
) {
    Column(modifier = Modifier.padding(top = 1.dp, bottom = 2.dp)) {
        for (i in clusters.indices step 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = clusters[i].replace(" ", ""),
                    color = color,
                    fontSize = textSize,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                )
                if (i + 1 < clusters.size) {
                    Text(
                        text = clusters[i + 1].replace(" ", ""),
                        color = color,
                        fontSize = textSize,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun cleanUsage(value: String): String = buildString {
    value.forEach { if (it.isDigit()) append(it) }
    append('%')
}

@Composable
private fun MiniItem(
    label: String,
    value: String,
    accent: Color,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = value,
            fontSize = 10.sp,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
    color: Color,
    size: TextUnit,
) {
    Row(
        modifier = Modifier.padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = size,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = value,
            color = color,
            fontSize = size,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}
