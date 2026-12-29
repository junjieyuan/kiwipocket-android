package pro.junjie.kiwipocket.ui.instances.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KeyValueRow
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.MetricProgressItem
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.components.SkeletonBlock
import pro.junjie.kiwipocket.ui.components.StatusBadge
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.util.Formatting

@Composable
fun InstanceDetailScreen(
    instanceId: Long,
    onBack: () -> Unit,
    onEditClick: () -> Unit = {},
    /** 实例删除成功后的回调（通常用于返回列表页）。 */
    onDeleted: () -> Unit = {},
    onReinstallClick: () -> Unit = {},
    onCredentialsClick: () -> Unit = {},
    onStatsClick: () -> Unit = {},
    onAbuseClick: () -> Unit = {},
    onNetworkClick: () -> Unit = {},
    onSnapshotsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onMigrationClick: () -> Unit = {},
    onIsoClick: () -> Unit = {},
    onTerminalClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: InstanceDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InstanceDetail(
        uiState = uiState,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onPowerAction = viewModel::performPowerAction,
        onEditClick = onEditClick,
        onDelete = { viewModel.deleteInstance(onDeleted) },
        onReinstallClick = onReinstallClick,
        onCredentialsClick = onCredentialsClick,
        onStatsClick = onStatsClick,
        onAbuseClick = onAbuseClick,
        onNetworkClick = onNetworkClick,
        onSnapshotsClick = onSnapshotsClick,
        onNotificationsClick = onNotificationsClick,
        onMigrationClick = onMigrationClick,
        onIsoClick = onIsoClick,
        onTerminalClick = onTerminalClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InstanceDetail(
    uiState: InstanceDetailUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPowerAction: (PowerAction) -> Unit,
    onEditClick: () -> Unit = {},
    onDelete: () -> Unit = {},
    onReinstallClick: () -> Unit = {},
    onCredentialsClick: () -> Unit = {},
    onStatsClick: () -> Unit = {},
    onAbuseClick: () -> Unit = {},
    onNetworkClick: () -> Unit = {},
    onSnapshotsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onMigrationClick: () -> Unit = {},
    onIsoClick: () -> Unit = {},
    onTerminalClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pendingAction by remember { mutableStateOf<PowerAction?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.action_copied)

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            KiwiTopAppBar(
                title = uiState.instance?.nickname ?: stringResource(R.string.instance_detail_title),
                subtitle =
                    uiState.instance?.veid?.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.instance_veid_format, it)
                    },
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                        )
                    }
                    DetailTopMenu(
                        isActionInProgress = uiState.isActionInProgress,
                        onForceStopClick = { pendingAction = PowerAction.KILL },
                        onDeleteClick = { showDeleteDialog = true },
                    )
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
                    DetailSkeleton(Modifier.fillMaxSize())
                }
                uiState.errorMessage != null && uiState.instance == null -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        BannerCard(message = uiState.errorMessage, tone = BannerTone.ERROR)
                    }
                }
                else -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        DetailContent(
                            veid = uiState.instance?.veid.orEmpty(),
                            serviceInfo = uiState.serviceInfo,
                            isActionInProgress = uiState.isActionInProgress,
                            isServiceInfoLoading = uiState.isCachedLoading || uiState.isLiveLoading,
                            liveError = uiState.liveError,
                            errorMessage = uiState.errorMessage,
                            onPowerActionClick = { pendingAction = it },
                            onCopied = {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(copiedMessage)
                                }
                            },
                            onStatsClick = onStatsClick,
                            onNetworkClick = onNetworkClick,
                            onSnapshotsClick = onSnapshotsClick,
                            onCredentialsClick = onCredentialsClick,
                            onMigrationClick = onMigrationClick,
                            onIsoClick = onIsoClick,
                            onTerminalClick = onTerminalClick,
                            onNotificationsClick = onNotificationsClick,
                            onAbuseClick = onAbuseClick,
                            onReinstallClick = onReinstallClick,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        PowerActionConfirmDialog(
            action = action,
            onConfirm = {
                pendingAction = null
                onPowerAction(action)
            },
            onDismiss = { pendingAction = null },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.confirm_delete_message,
                        uiState.instance?.nickname.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/**
 * 顶栏精简更多菜单：仅收纳极低频/高风险操作（强制断电、从本地移除实例），
 * 常用电源控制与管理功能均直观排布在页面卡片与功能网格中。
 */
@Composable
private fun DetailTopMenu(
    isActionInProgress: Boolean,
    onForceStopClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.action_more),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onForceStopClick()
                },
                enabled = !isActionInProgress,
                leadingIcon = {
                    Icon(
                        imageVector = KiwiIcons.PowerOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.action_force_stop),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onDeleteClick()
                },
                enabled = !isActionInProgress,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.confirm_delete_title),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
            )
        }
    }
}

@Composable
private fun DetailContent(
    veid: String,
    serviceInfo: ServiceInfo?,
    isActionInProgress: Boolean,
    isServiceInfoLoading: Boolean,
    liveError: String?,
    errorMessage: String?,
    onPowerActionClick: (PowerAction) -> Unit,
    onCopied: () -> Unit,
    onStatsClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onSnapshotsClick: () -> Unit,
    onCredentialsClick: () -> Unit,
    onMigrationClick: () -> Unit,
    onIsoClick: () -> Unit,
    onTerminalClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAbuseClick: () -> Unit,
    onReinstallClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        errorMessage?.let {
            BannerCard(message = it, tone = BannerTone.ERROR)
        }

        OverviewAndPowerCard(
            serviceInfo = serviceInfo,
            veid = veid,
            isServiceInfoLoading = isServiceInfoLoading,
            isActionInProgress = isActionInProgress,
            onPowerActionClick = onPowerActionClick,
            onCopied = onCopied,
        )

        ResourceUsageCard(
            serviceInfo = serviceInfo,
            isServiceInfoLoading = isServiceInfoLoading,
            liveError = liveError,
        )

        ManagementGridSection(
            onStatsClick = onStatsClick,
            onNetworkClick = onNetworkClick,
            onSnapshotsClick = onSnapshotsClick,
            onCredentialsClick = onCredentialsClick,
            onMigrationClick = onMigrationClick,
            onIsoClick = onIsoClick,
            onTerminalClick = onTerminalClick,
            onNotificationsClick = onNotificationsClick,
            onAbuseClick = onAbuseClick,
        )

        MaintenanceSection(onReinstallClick = onReinstallClick)

        Spacer(Modifier.height(12.dp))
    }
}

/**
 * 节点信息 + 快捷电源控制主卡片。
 */
@Composable
private fun OverviewAndPowerCard(
    serviceInfo: ServiceInfo?,
    veid: String,
    isServiceInfoLoading: Boolean,
    isActionInProgress: Boolean,
    onPowerActionClick: (PowerAction) -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isStatusLoading =
        isServiceInfoLoading && (serviceInfo == null || serviceInfo.status == InstanceStatus.UNKNOWN)

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.detail_overview_title),
        subtitle = serviceInfo?.vmType?.uppercase(),
        subtitleLoading = isServiceInfoLoading && serviceInfo?.vmType == null,
        icon = KiwiIcons.Server,
        trailingHeader = {
            StatusBadge(
                status = serviceInfo?.status,
                isLoading = isStatusLoading,
            )
        },
    ) {
        val mainIp = serviceInfo?.mainIp
        if (mainIp != null || isServiceInfoLoading) {
            KeyValueRow(
                label = stringResource(R.string.detail_ip),
                value = mainIp,
                isLoading = mainIp == null,
                monospace = true,
                copyable = true,
                onCopied = onCopied,
            )
        }
        val hostname = serviceInfo?.hostname
        if (hostname != null || isServiceInfoLoading) {
            KeyValueRow(
                label = stringResource(R.string.detail_hostname),
                value = hostname,
                isLoading = hostname == null,
                monospace = true,
                copyable = true,
                onCopied = onCopied,
            )
        }
        KeyValueRow(
            label = stringResource(R.string.detail_veid),
            value = veid,
            monospace = true,
            copyable = true,
            onCopied = onCopied,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        if (isActionInProgress) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.detail_action_in_progress),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape),
                )
            }
        }

        Text(
            text = stringResource(R.string.detail_power_controls),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        PowerControlRow(
            status = serviceInfo?.status,
            enabled = !isActionInProgress,
            onPowerActionClick = onPowerActionClick,
        )
    }
}

/**
 * 电源控制按钮栏：根据运行状态高亮推荐主按钮（已停止时突出「开机」，运行中采用柔和色调按钮）。
 */
@Composable
private fun PowerControlRow(
    status: InstanceStatus?,
    enabled: Boolean,
    onPowerActionClick: (PowerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val isStopped = status == InstanceStatus.STOPPED
        if (isStopped) {
            Button(
                onClick = { onPowerActionClick(PowerAction.START) },
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(KiwiIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_start), maxLines = 1)
            }
        } else {
            FilledTonalButton(
                onClick = { onPowerActionClick(PowerAction.START) },
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(KiwiIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_start), maxLines = 1)
            }
        }

        FilledTonalButton(
            onClick = { onPowerActionClick(PowerAction.RESTART) },
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(KiwiIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_restart), maxLines = 1)
        }

        OutlinedButton(
            onClick = { onPowerActionClick(PowerAction.STOP) },
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(KiwiIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_stop), maxLines = 1)
        }
    }
}

/**
 * 资源用量卡片：流量、内存、磁盘圆角进度条与系统负载胶囊。
 */
@Composable
private fun ResourceUsageCard(
    serviceInfo: ServiceInfo?,
    isServiceInfoLoading: Boolean,
    liveError: String?,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.detail_resource_usage),
        icon = KiwiIcons.Stats,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        val used = serviceInfo?.dataUsedBytes
        val quota = serviceInfo?.monthlyDataQuotaBytes
        val resetEpoch = serviceInfo?.dataNextResetEpochSeconds
        val trafficValue =
            if (used == null && isServiceInfoLoading) {
                null
            } else {
                stringResource(
                    R.string.detail_usage_pair_format,
                    Formatting.formatBytes(used),
                    Formatting.formatBytes(quota),
                )
            }
        val resetSubtitle =
            if (resetEpoch == null && isServiceInfoLoading) {
                null
            } else {
                stringResource(R.string.detail_data_reset_format, Formatting.formatDate(resetEpoch))
            }
        MetricProgressItem(
            icon = KiwiIcons.Traffic,
            label = stringResource(R.string.detail_traffic_label),
            valueText = trafficValue,
            ratio = Formatting.usageRatio(used, quota),
            subtitle = resetSubtitle,
            subtitleLoading = resetSubtitle == null && isServiceInfoLoading,
            isLoading = used == null && isServiceInfoLoading,
        )

        val memUsed = serviceInfo?.memoryUsedBytes
        val memTotal = serviceInfo?.memoryTotalBytes
        if (memUsed != null || memTotal != null || isServiceInfoLoading) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            val memValue =
                if (memUsed == null && isServiceInfoLoading) {
                    null
                } else {
                    stringResource(
                        R.string.detail_usage_pair_format,
                        Formatting.formatBytes(memUsed),
                        Formatting.formatBytes(memTotal),
                    )
                }
            MetricProgressItem(
                icon = KiwiIcons.Memory,
                label = stringResource(R.string.detail_memory_label),
                valueText = memValue,
                ratio = Formatting.usageRatio(memUsed, memTotal),
                isLoading = memUsed == null && isServiceInfoLoading,
            )
        }

        val diskUsed = serviceInfo?.diskUsedBytes
        val diskTotal = serviceInfo?.diskTotalBytes
        if (diskUsed != null || diskTotal != null || isServiceInfoLoading) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            val diskValue =
                if (diskUsed == null && isServiceInfoLoading) {
                    null
                } else {
                    stringResource(
                        R.string.detail_usage_pair_format,
                        Formatting.formatBytes(diskUsed),
                        Formatting.formatBytes(diskTotal),
                    )
                }
            MetricProgressItem(
                icon = KiwiIcons.Storage,
                label = stringResource(R.string.detail_disk_label),
                valueText = diskValue,
                ratio = Formatting.usageRatio(diskUsed, diskTotal),
                isLoading = diskUsed == null && isServiceInfoLoading,
            )
        }

        val load = serviceInfo?.loadAverage
        if (load != null || isServiceInfoLoading) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            LoadAverageRow(
                load = load,
                isValueLoading = load == null && isServiceInfoLoading,
            )
        }

        // 宿主机限流提示（is_cpu_throttled / is_disk_throttled，KVM 与 OVZ 均可能返回）。
        if (serviceInfo?.cpuThrottled == true) {
            BannerCard(
                message = stringResource(R.string.detail_cpu_throttled),
                tone = BannerTone.WARNING,
            )
        }
        if (serviceInfo?.diskThrottled == true) {
            BannerCard(
                message = stringResource(R.string.detail_disk_throttled),
                tone = BannerTone.WARNING,
            )
        }

        liveError?.let {
            BannerCard(
                message = stringResource(R.string.detail_live_error_format, it),
                tone = BannerTone.WARNING,
            )
        }
    }
}

/**
 * 功能与管理双列 Bento 网格：将原本藏在右上角菜单中的 8 项管理能力直观铺开。
 */
@Composable
private fun ManagementGridSection(
    onStatsClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onSnapshotsClick: () -> Unit,
    onCredentialsClick: () -> Unit,
    onMigrationClick: () -> Unit,
    onIsoClick: () -> Unit,
    onTerminalClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAbuseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val features =
        listOf(
            FeatureTileItem(
                icon = KiwiIcons.Stats,
                title = stringResource(R.string.stats_title),
                subtitle = stringResource(R.string.detail_stats_subtitle),
                onClick = onStatsClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Network,
                title = stringResource(R.string.network_title),
                subtitle = stringResource(R.string.detail_network_subtitle),
                onClick = onNetworkClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Snapshots,
                title = stringResource(R.string.snapshots_title),
                subtitle = stringResource(R.string.detail_snapshots_subtitle),
                onClick = onSnapshotsClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Key,
                title = stringResource(R.string.credentials_title),
                subtitle = stringResource(R.string.detail_credentials_subtitle),
                onClick = onCredentialsClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Migration,
                title = stringResource(R.string.migration_title),
                subtitle = stringResource(R.string.detail_migration_subtitle),
                onClick = onMigrationClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Iso,
                title = stringResource(R.string.iso_title),
                subtitle = stringResource(R.string.detail_iso_subtitle),
                onClick = onIsoClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Terminal,
                title = stringResource(R.string.terminal_title),
                subtitle = stringResource(R.string.detail_terminal_subtitle),
                onClick = onTerminalClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Notifications,
                title = stringResource(R.string.notifications_title),
                subtitle = stringResource(R.string.detail_notifications_subtitle),
                onClick = onNotificationsClick,
            ),
            FeatureTileItem(
                icon = KiwiIcons.Shield,
                title = stringResource(R.string.abuse_title),
                subtitle = stringResource(R.string.detail_abuse_subtitle),
                onClick = onAbuseClick,
            ),
        )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_management_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        features.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { item ->
                    FeatureTile(
                        item = item,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private data class FeatureTileItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
)

@Composable
private fun FeatureTile(
    item: FeatureTileItem,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = item.onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 系统维护专区：将重装系统与常规功能隔离，既方便找到又避免误操作。
 */
@Composable
private fun MaintenanceSection(
    onReinstallClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_system_maintenance),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(
            onClick = onReinstallClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = KiwiIcons.Reinstall,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.detail_reinstall),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.detail_reinstall_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = KiwiIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 整页骨架屏：匹配重构后的卡片式布局。 */
@Composable
private fun DetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(
            title = stringResource(R.string.detail_overview_title),
            icon = KiwiIcons.Server,
            subtitleLoading = true,
            trailingHeader = { SkeletonBlock(Modifier.size(width = 72.dp, height = 28.dp), shape = CircleShape) },
        ) {
            KeyValueRow(stringResource(R.string.detail_ip), value = null, isLoading = true)
            KeyValueRow(stringResource(R.string.detail_hostname), value = null, isLoading = true)
            KeyValueRow(stringResource(R.string.detail_veid), value = null, isLoading = true)
        }
        SectionCard(
            title = stringResource(R.string.detail_resource_usage),
            icon = KiwiIcons.Stats,
        ) {
            MetricProgressItem(
                icon = KiwiIcons.Traffic,
                label = stringResource(R.string.detail_traffic_label),
                valueText = null,
                ratio = null,
                subtitleLoading = true,
                isLoading = true,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            MetricProgressItem(
                icon = KiwiIcons.Memory,
                label = stringResource(R.string.detail_memory_label),
                valueText = null,
                ratio = null,
                isLoading = true,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            MetricProgressItem(
                icon = KiwiIcons.Storage,
                label = stringResource(R.string.detail_disk_label),
                valueText = null,
                ratio = null,
                isLoading = true,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            LoadAverageRow(load = null, isValueLoading = true)
        }
    }
}

@Composable
private fun PowerActionConfirmDialog(
    action: PowerAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, message) =
        when (action) {
            PowerAction.START ->
                stringResource(R.string.confirm_start_title) to stringResource(R.string.confirm_start_message)
            PowerAction.STOP ->
                stringResource(R.string.confirm_stop_title) to stringResource(R.string.confirm_stop_message)
            PowerAction.RESTART ->
                stringResource(R.string.confirm_restart_title) to stringResource(R.string.confirm_restart_message)
            PowerAction.KILL ->
                stringResource(R.string.confirm_kill_title) to stringResource(R.string.confirm_kill_message)
        }
    val isDestructive = action == PowerAction.KILL || action == PowerAction.STOP
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            if (isDestructive) {
                Button(
                    onClick = onConfirm,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_confirm)) }
            } else {
                Button(onClick = onConfirm) { Text(stringResource(R.string.action_confirm)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoadAverageRow(
    load: LoadAverage?,
    modifier: Modifier = Modifier,
    isValueLoading: Boolean = false,
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            state = tooltipState,
            enableUserInput = false,
            tooltip = {
                PlainTooltip {
                    Text(stringResource(R.string.detail_load_average_tip))
                }
            },
        ) {
            Row(
                Modifier.combinedClickable(
                    onClick = {
                        if (tooltipState.isVisible) {
                            tooltipState.dismiss()
                        } else {
                            coroutineScope.launch { tooltipState.show() }
                        }
                    },
                    onLongClick = { coroutineScope.launch { tooltipState.show() } },
                ),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.detail_load_average),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = stringResource(R.string.detail_load_average_tip),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (load == null) {
            if (isValueLoading) {
                SkeletonBlock(Modifier.size(width = 140.dp, height = 20.dp))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "1m" to load.load1,
                    "5m" to load.load5,
                    "15m" to load.load15,
                ).forEach { (window, value) ->
                    val text = Formatting.formatLoadWindow(window, value)
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1280)
@Composable
private fun InstanceDetailPreview() {
    val baseInfo =
        ServiceInfo(
            hostname = "tokyo-node-01",
            vmType = "kvm",
            mainIp = "198.51.100.100",
            dataUsedBytes = 128_849_018_880,
            monthlyDataQuotaBytes = 1_073_741_824_000,
            dataNextResetEpochSeconds = 1_767_225_600,
            memoryTotalBytes = 2_147_483_648,
            diskTotalBytes = 42_949_672_960,
        )
    KiwiPocketTheme(dynamicColor = false) {
        InstanceDetail(
            uiState =
                InstanceDetailUiState(
                    instance =
                        VpsInstance(
                            id = 1,
                            nickname = "Tokyo CN2 GIA",
                            veid = "1234567",
                            createdAt = 0L,
                        ),
                    cachedInfo = baseInfo,
                    liveInfo =
                        baseInfo.copy(
                            status = InstanceStatus.RUNNING,
                            memoryUsedBytes = 734_003_200,
                            diskUsedBytes = 12_884_901_888,
                            loadAverage = LoadAverage(0.18f, 0.14f, 0.09f),
                        ),
                    isLoading = false,
                ),
            onBack = {},
            onRefresh = {},
            onPowerAction = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 1280)
@Composable
private fun InstanceDetailDarkPreview() {
    val baseInfo =
        ServiceInfo(
            hostname = "tokyo-node-01",
            vmType = "kvm",
            mainIp = "198.51.100.100",
            dataUsedBytes = 898_849_018_880,
            monthlyDataQuotaBytes = 1_073_741_824_000,
            dataNextResetEpochSeconds = 1_767_225_600,
            memoryTotalBytes = 2_147_483_648,
            diskTotalBytes = 42_949_672_960,
        )
    KiwiPocketTheme(darkTheme = true, dynamicColor = false) {
        InstanceDetail(
            uiState =
                InstanceDetailUiState(
                    instance =
                        VpsInstance(
                            id = 1,
                            nickname = "Tokyo CN2 GIA",
                            veid = "1234567",
                            createdAt = 0L,
                        ),
                    cachedInfo = baseInfo,
                    liveInfo =
                        baseInfo.copy(
                            status = InstanceStatus.RUNNING,
                            memoryUsedBytes = 1_534_003_200,
                            diskUsedBytes = 12_884_901_888,
                            loadAverage = LoadAverage(0.42f, 0.31f, 0.25f),
                        ),
                    isLoading = false,
                ),
            onBack = {},
            onRefresh = {},
            onPowerAction = {},
        )
    }
}
