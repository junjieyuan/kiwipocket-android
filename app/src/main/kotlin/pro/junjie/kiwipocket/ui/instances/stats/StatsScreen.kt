package pro.junjie.kiwipocket.ui.instances.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.AuditLogEntry
import pro.junjie.kiwipocket.domain.model.UsageStatPoint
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
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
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
                    Text(
                        text = uiState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    )
                }
                else -> {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        UsageSection(uiState.usagePoints)
                        HorizontalDivider()
                        AuditSection(uiState.auditEntries)
                        uiState.errorMessage?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 用量统计区：网络流量折线图 + 周期汇总。 */
@Composable
private fun UsageSection(
    points: List<UsageStatPoint>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.stats_usage_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (points.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        NetworkChart(points = points)
        ChartLegend()
        val totalIn = points.sumOf { it.networkInBytes ?: 0 }
        val totalOut = points.sumOf { it.networkOutBytes ?: 0 }
        val totalDiskRead = points.sumOf { it.diskReadBytes ?: 0 }
        val totalDiskWrite = points.sumOf { it.diskWriteBytes ?: 0 }
        val cpuAvg = points.mapNotNull { it.cpuUsagePercent }.average()
        SummaryRow(stringResource(R.string.stats_total_in), Formatting.formatBytes(totalIn))
        SummaryRow(stringResource(R.string.stats_total_out), Formatting.formatBytes(totalOut))
        if (points.any { it.cpuUsagePercent != null }) {
            SummaryRow(
                stringResource(R.string.stats_cpu_avg),
                Formatting.formatPercent(cpuAvg),
            )
        }
        SummaryRow(stringResource(R.string.stats_disk_read), Formatting.formatBytes(totalDiskRead))
        SummaryRow(stringResource(R.string.stats_disk_write), Formatting.formatBytes(totalDiskWrite))
        SummaryRow(
            stringResource(R.string.stats_range),
            stringResource(
                R.string.stats_range_format,
                Formatting.formatDateTime(points.first().timestampEpochSeconds),
                Formatting.formatDateTime(points.last().timestampEpochSeconds),
                points.size,
            ),
        )
    }
}

/**
 * 网络流量折线图（无第三方图表依赖）：流入 / 流出两条折线，
 * 纵轴按数据最大值自适应缩放。
 */
@Composable
private fun NetworkChart(
    points: List<UsageStatPoint>,
    modifier: Modifier = Modifier,
) {
    val inColor = MaterialTheme.colorScheme.primary
    val outColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxValue =
        maxOf(
            points.maxOfOrNull { it.networkInBytes ?: 0L } ?: 0L,
            points.maxOfOrNull { it.networkOutBytes ?: 0L } ?: 0L,
        ).coerceAtLeast(1L)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(160.dp),
    ) {
        // 三条水平参考线（25% / 50% / 75% / 100% 中的中间两条 + 顶线）
        val fractions = listOf(0.5f, 1.0f)
        fractions.forEach { fraction ->
            drawLine(
                color = gridColor,
                start = Offset(0f, size.height * (1 - fraction)),
                end = Offset(size.width, size.height * (1 - fraction)),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (points.size < 2) {
            // 单点无法成线：画一个数据点
            drawCircle(
                color = inColor,
                radius = 3.dp.toPx(),
                center = Offset(size.width / 2, size.height * (1 - ((points.firstOrNull()?.networkInBytes ?: 0L) / maxValue).toFloat())),
            )
            return@Canvas
        }
        val inPath = Path()
        val outPath = Path()
        points.forEachIndexed { index, point ->
            val x = size.width * index / (points.size - 1).toFloat()
            val yIn = size.height * (1 - ((point.networkInBytes ?: 0L).toFloat() / maxValue))
            val yOut = size.height * (1 - ((point.networkOutBytes ?: 0L).toFloat() / maxValue))
            if (index == 0) {
                inPath.moveTo(x, yIn)
                outPath.moveTo(x, yOut)
            } else {
                inPath.lineTo(x, yIn)
                outPath.lineTo(x, yOut)
            }
        }
        drawPath(inPath, color = inColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(outPath, color = outColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
    // 纵轴最大值提示
    Text(
        text = stringResource(R.string.stats_chart_max_format, Formatting.formatBytes(maxValue)),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** 图例：流入 / 流出。 */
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
    color: androidx.compose.ui.graphics.Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
private fun SummaryRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 审计日志区：按时间倒序的记录列表。 */
@Composable
private fun AuditSection(
    entries: List<AuditLogEntry>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.stats_audit_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (entries.isEmpty()) {
            Text(
                text = stringResource(R.string.stats_audit_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        entries.forEach { entry ->
            AuditEntryRow(entry)
        }
    }
}

@Composable
private fun AuditEntryRow(
    entry: AuditLogEntry,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry.type != null) {
                Text(
                    text = entry.type,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsPreview() {
    val now = 1_767_225_600L
    val points =
        (0 until 24).map { i ->
            UsageStatPoint(
                timestampEpochSeconds = now - (23 - i) * 3600,
                cpuUsagePercent = ((5 + i * 3) % 60).toLong(),
                networkInBytes = 104_857_600L + i * 1_048_576,
                networkOutBytes = 52_428_800L + i * 524_288,
                diskReadBytes = 10_485_760L,
                diskWriteBytes = 5_242_880L,
            )
        }
    KiwiPocketTheme {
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