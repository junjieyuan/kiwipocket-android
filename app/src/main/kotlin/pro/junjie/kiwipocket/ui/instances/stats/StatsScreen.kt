package pro.junjie.kiwipocket.ui.instances.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KeyValueRow
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.util.Formatting

@Composable
fun StatsScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Stats(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Stats(
    uiState: StatsUiState,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.stats_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                        Icon(
                            imageVector = KiwiIcons.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.usagePoints.isEmpty() && uiState.auditEntries.isEmpty() -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        BannerCard(message = uiState.errorMessage, tone = BannerTone.ERROR)
                    }
                }
                else -> {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }
                        UsageSection(uiState.usagePoints)
                        AuditSection(uiState.auditEntries)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageSection(
    points: List<UsageStatPoint>,
    modifier: Modifier = Modifier,
) {
    val maxValue =
        maxOf(
            points.maxOfOrNull { it.networkInBytes ?: 0L } ?: 0L,
            points.maxOfOrNull { it.networkOutBytes ?: 0L } ?: 0L,
        ).coerceAtLeast(1L)

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.stats_usage_title),
        icon = KiwiIcons.Stats,
        trailingHeader =
            if (points.isNotEmpty()) {
                {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stringResource(R.string.stats_chart_max_format, Formatting.formatBytes(maxValue)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            } else {
                null
            },
    ) {
        if (points.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NetworkChart(points = points, maxValue = maxValue)
                ChartLegend()
            }
        }

        val totalIn = points.sumOf { it.networkInBytes ?: 0 }
        val totalOut = points.sumOf { it.networkOutBytes ?: 0 }
        val totalDiskRead = points.sumOf { it.diskReadBytes ?: 0 }
        val totalDiskWrite = points.sumOf { it.diskWriteBytes ?: 0 }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatMetricTile(
                label = stringResource(R.string.stats_total_in),
                value = Formatting.formatBytes(totalIn),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            StatMetricTile(
                label = stringResource(R.string.stats_total_out),
                value = Formatting.formatBytes(totalOut),
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatMetricTile(
                label = stringResource(R.string.stats_disk_read),
                value = Formatting.formatBytes(totalDiskRead),
                modifier = Modifier.weight(1f),
            )
            StatMetricTile(
                label = stringResource(R.string.stats_disk_write),
                value = Formatting.formatBytes(totalDiskWrite),
                modifier = Modifier.weight(1f),
            )
        }

        if (points.any { it.cpuUsagePercent != null }) {
            val cpuAvg = points.mapNotNull { it.cpuUsagePercent }.average()
            StatMetricTile(
                label = stringResource(R.string.stats_cpu_avg),
                value = Formatting.formatPercent(cpuAvg),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        KeyValueRow(
            label = stringResource(R.string.stats_range),
            value =
                stringResource(
                    R.string.stats_range_format,
                    Formatting.formatDateTime(points.first().timestampEpochSeconds),
                    Formatting.formatDateTime(points.last().timestampEpochSeconds),
                    points.size,
                ),
        )
    }
}

@Composable
private fun StatMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
            )
        }
    }
}

@Composable
private fun NetworkChart(
    points: List<UsageStatPoint>,
    maxValue: Long,
    modifier: Modifier = Modifier,
) {
    val inColor = MaterialTheme.colorScheme.primary
    val outColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(160.dp),
    ) {
        listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { fraction ->
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * (1 - fraction)),
                end = Offset(size.width, size.height * (1 - fraction)),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (points.size < 2) {
            drawCircle(
                color = inColor,
                radius = 4.dp.toPx(),
                center =
                    Offset(
                        size.width / 2,
                        size.height * (1 - ((points.firstOrNull()?.networkInBytes ?: 0L) / maxValue).toFloat()),
                    ),
            )
            return@Canvas
        }
        val inPath = Path()
        val inFillPath = Path()
        val outPath = Path()

        points.forEachIndexed { index, point ->
            val x = size.width * index / (points.size - 1).toFloat()
            val yIn = size.height * (1 - ((point.networkInBytes ?: 0L).toFloat() / maxValue))
            val yOut = size.height * (1 - ((point.networkOutBytes ?: 0L).toFloat() / maxValue))
            if (index == 0) {
                inPath.moveTo(x, yIn)
                inFillPath.moveTo(x, size.height)
                inFillPath.lineTo(x, yIn)
                outPath.moveTo(x, yOut)
            } else {
                inPath.lineTo(x, yIn)
                inFillPath.lineTo(x, yIn)
                outPath.lineTo(x, yOut)
            }
        }
        inFillPath.lineTo(size.width, size.height)
        inFillPath.close()

        drawPath(
            path = inFillPath,
            brush =
                Brush.verticalGradient(
                    colors = listOf(inColor.copy(alpha = 0.22f), Color.Transparent),
                ),
        )
        drawPath(
            inPath,
            color = inColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            outPath,
            color = outColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun ChartLegend(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LegendItem(color = MaterialTheme.colorScheme.primary, label = stringResource(R.string.stats_network_in))
        LegendItem(color = MaterialTheme.colorScheme.tertiary, label = stringResource(R.string.stats_network_out))
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AuditSection(
    entries: List<AuditLogEntry>,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.stats_audit_title),
        icon = KiwiIcons.Shield,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        if (entries.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_audit_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }
        entries.forEach { entry ->
            AuditEntryCard(entry)
        }
    }
}

@Composable
private fun AuditEntryCard(
    entry: AuditLogEntry,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (entry.type != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = entry.type,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Spacer(Modifier)
                }
                Text(
                    text = Formatting.formatDateTime(entry.timestampEpochSeconds),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            entry.description?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium)
            }
            entry.ip?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun StatsPreview() {
    val now = 1_767_225_600L
    val points =
        (0 until 24).map { i ->
            UsageStatPoint(
                timestampEpochSeconds = now - (23 - i) * 3600,
                cpuUsagePercent = ((8 + i * 3) % 55).toLong(),
                networkInBytes = 84_857_600L + (i % 6) * 25_048_576,
                networkOutBytes = 42_428_800L + (i % 5) * 14_524_288,
                diskReadBytes = 10_485_760L,
                diskWriteBytes = 5_242_880L,
            )
        }
    KiwiPocketTheme(dynamicColor = false) {
        Stats(
            uiState =
                StatsUiState(
                    isLoading = false,
                    usagePoints = points,
                    auditEntries =
                        listOf(
                            AuditLogEntry(
                                timestampEpochSeconds = now - 3600,
                                type = "power",
                                ip = "198.51.100.100",
                                description = "Instance restarted via KiwiVM",
                            ),
                            AuditLogEntry(
                                timestampEpochSeconds = now - 86400,
                                type = "reinstall",
                                description = "OS reinstalled: debian-12",
                            ),
                        ),
                ),
            onRefresh = {},
            onBack = {},
        )
    }
}
