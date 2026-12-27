package pro.junjie.kiwipocket.ui.instances.detail

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.InstanceStatus
import pro.junjie.kiwipocket.domain.model.LoadAverage
import pro.junjie.kiwipocket.domain.model.PowerAction
import pro.junjie.kiwipocket.domain.model.ServiceInfo
import pro.junjie.kiwipocket.domain.model.VpsInstance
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
    modifier: Modifier = Modifier,
) {
    var pendingAction by remember { mutableStateOf<PowerAction?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(uiState.instance?.nickname ?: stringResource(R.string.instance_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    // 低频/危险操作（编辑、删除、重装、开关机/重启）统一收入溢出菜单，避免误触
                    DetailOverflowMenu(
                        isActionInProgress = uiState.isActionInProgress,
                        onEditClick = onEditClick,
                        onDeleteClick = { showDeleteDialog = true },
                        onReinstallClick = onReinstallClick,
                        onCredentialsClick = onCredentialsClick,
                        onStatsClick = onStatsClick,
                        onAbuseClick = onAbuseClick,
                        onNetworkClick = onNetworkClick,
                        onSnapshotsClick = onSnapshotsClick,
                        onNotificationsClick = onNotificationsClick,
                        onMigrationClick = onMigrationClick,
                        onIsoClick = onIsoClick,
                        onPowerAction = { pendingAction = it },
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                uiState.isLoading -> {
                    // 整页骨架屏取代加载指示器：冷启动/首次进入不再出现转圈
                    DetailSkeleton(Modifier.fillMaxSize())
                }
                uiState.errorMessage != null && uiState.instance == null -> {
                    ErrorState(uiState.errorMessage, Modifier.align(Alignment.Center))
                }
                else -> {
                    // 下拉刷新取代顶栏刷新按钮
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        DetailContent(
                            veid = uiState.instance?.veid.orEmpty(),
                            serviceInfo = uiState.serviceInfo,
                            isActionInProgress = uiState.isActionInProgress,
                            errorMessage = uiState.errorMessage,
                            // 缓存或实时接口任一加载中时，服务信息字段显示骨架屏
                            isServiceInfoLoading = uiState.isCachedLoading || uiState.isLiveLoading,
                            liveError = uiState.liveError,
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
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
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

@Composable
private fun DetailContent(
    veid: String,
    serviceInfo: ServiceInfo?,
    isActionInProgress: Boolean,
    isServiceInfoLoading: Boolean,
    liveError: String?,
    errorMessage: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusSection(serviceInfo = serviceInfo, veid = veid, isServiceInfoLoading = isServiceInfoLoading)
        if (isActionInProgress) {
            Text(
                text = stringResource(R.string.detail_action_in_progress),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        ResourceUsageSection(serviceInfo = serviceInfo, isServiceInfoLoading = isServiceInfoLoading)
        liveError?.let {
            Text(
                text = stringResource(R.string.detail_live_error_format, it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * 顶栏右上角溢出菜单：编辑/删除/重装/电源操作均属低频操作，收入菜单避免主界面误触。
 * 电源操作点击后仍走 [PowerActionConfirmDialog] 二次确认，删除走确认对话框，重装跳转独立页面。
 */
@Composable
private fun DetailOverflowMenu(
    isActionInProgress: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReinstallClick: () -> Unit,
    onCredentialsClick: () -> Unit,
    onStatsClick: () -> Unit,
    onAbuseClick: () -> Unit,
    onNetworkClick: () -> Unit,
    onSnapshotsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMigrationClick: () -> Unit,
    onIsoClick: () -> Unit,
    onPowerAction: (PowerAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onEditClick()
                },
                text = { Text(stringResource(R.string.action_edit)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onCredentialsClick()
                },
                text = { Text(stringResource(R.string.credentials_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onStatsClick()
                },
                text = { Text(stringResource(R.string.stats_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onAbuseClick()
                },
                text = { Text(stringResource(R.string.abuse_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onNetworkClick()
                },
                text = { Text(stringResource(R.string.network_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onSnapshotsClick()
                },
                text = { Text(stringResource(R.string.snapshots_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onNotificationsClick()
                },
                text = { Text(stringResource(R.string.notifications_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onMigrationClick()
                },
                text = { Text(stringResource(R.string.migration_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onIsoClick()
                },
                text = { Text(stringResource(R.string.iso_title)) },
            )
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onDeleteClick()
                },
                enabled = !isActionInProgress,
                // 删除为危险操作，错误色标识
                text = {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
            )
            HorizontalDivider()
            // 重装系统会清空系统盘，属危险操作：错误色标识，点击跳转独立重装页
            DropdownMenuItem(
                onClick = {
                    expanded = false
                    onReinstallClick()
                },
                text = {
                    Text(
                        text = stringResource(R.string.detail_reinstall),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
            )
            HorizontalDivider()
            val powerItems = listOf(
                PowerAction.START to R.string.action_start,
                PowerAction.STOP to R.string.action_stop,
                PowerAction.RESTART to R.string.action_restart,
                PowerAction.KILL to R.string.action_force_stop,
            )
            powerItems.forEach { (action, labelRes) ->
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onPowerAction(action)
                    },
                    enabled = !isActionInProgress,
                    text = {
                        // 强制关机等危险项用错误色标识
                        Text(
                            text = stringResource(labelRes),
                            color =
                                if (action == PowerAction.KILL) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        )
                    },
                )
            }
        }
    }
}

/** 骨架屏占位：呼吸灰块。 */
@Composable
private fun SkeletonPlaceholder(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    shape: Shape = RoundedCornerShape(4.dp),
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 700), repeatMode = RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)),
    )
}

/** 进度条骨架：高度与 [LinearProgressIndicator] 一致，全圆角。 */
@Composable
private fun SkeletonProgressBar(modifier: Modifier = Modifier) {
    SkeletonPlaceholder(
        modifier = modifier.fillMaxWidth(),
        height = 4.dp,
        shape = CircleShape,
    )
}

/** 骨架行：左侧为真实标签文本，右侧呼吸灰块占位值。 */
@Composable
private fun SkeletonValueRow(label: String, valueWidthFraction: Float, modifier: Modifier = Modifier) {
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
        SkeletonPlaceholder(Modifier.fillMaxWidth(valueWidthFraction))
    }
}

/** 整页骨架屏：镜像 [DetailContent] 的真实布局，用于首帧数据就绪前占位。 */
@Composable
private fun DetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SkeletonValueRow(stringResource(R.string.detail_status), 0.2f)
            SkeletonValueRow(stringResource(R.string.detail_hostname), 0.4f)
            SkeletonValueRow(stringResource(R.string.detail_ip), 0.45f)
            SkeletonValueRow(stringResource(R.string.detail_veid), 0.3f)
        }
        HorizontalDivider()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.detail_resource_usage),
                style = MaterialTheme.typography.titleSmall,
            )
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.55f))
            SkeletonProgressBar()
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.4f))
            SkeletonProgressBar()
            SkeletonValueRow(stringResource(R.string.detail_load_average), 0.3f)
        }
    }
}

@Composable
private fun StatusSection(
    serviceInfo: ServiceInfo?,
    veid: String,
    isServiceInfoLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // 缓存接口无运行状态：数据未到达或实时值未返回前显示骨架屏
        val statusText =
            if (isServiceInfoLoading &&
                (serviceInfo == null || serviceInfo.status == InstanceStatus.UNKNOWN)
            ) {
                null
            } else {
                statusLabel(serviceInfo?.status)
            }
        // 加载期间各字段行始终存在：无值时同行显示骨架块，
        // 保证数据到达前后行数与行高一致，避免内容被挤动
        InfoRow(stringResource(R.string.detail_status), statusText, isValueLoading = statusText == null)
        val hostname = serviceInfo?.hostname
        if (hostname != null || isServiceInfoLoading) {
            InfoRow(stringResource(R.string.detail_hostname), hostname, isValueLoading = hostname == null)
        }
        val mainIp = serviceInfo?.mainIp
        if (mainIp != null || isServiceInfoLoading) {
            InfoRow(stringResource(R.string.detail_ip), mainIp, isValueLoading = mainIp == null)
        }
        InfoRow(stringResource(R.string.detail_veid), veid)
    }
}

@Composable
private fun ResourceUsageSection(
    serviceInfo: ServiceInfo?,
    isServiceInfoLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_resource_usage),
            style = MaterialTheme.typography.titleSmall,
        )
        val used = serviceInfo?.dataUsedBytes
        val quota = serviceInfo?.monthlyDataQuotaBytes
        if (used == null && isServiceInfoLoading) {
            // 流量用量尚未返回：骨架屏占位
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.55f))
            SkeletonProgressBar()
        } else {
            Text(
                text = stringResource(
                    R.string.detail_data_usage_format,
                    Formatting.formatBytes(used),
                    Formatting.formatBytes(quota),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            val ratio = Formatting.usageRatio(used, quota)
            if (ratio != null) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val resetEpoch = serviceInfo?.dataNextResetEpochSeconds
        if (resetEpoch == null && isServiceInfoLoading) {
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.35f))
        } else {
            Text(
                text = stringResource(
                    R.string.detail_data_reset_format,
                    Formatting.formatDate(resetEpoch),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val memUsed = serviceInfo?.memoryUsedBytes
        val memTotal = serviceInfo?.memoryTotalBytes
        if (memUsed == null && isServiceInfoLoading) {
            // 内存占用仅实时接口有值，加载期间显示骨架屏
            Text(
                text = stringResource(R.string.detail_memory_usage_format, "", ""),
                style = MaterialTheme.typography.bodyMedium,
            )
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.4f))
        } else if (memUsed != null || memTotal != null) {
            Text(
                text = stringResource(
                    R.string.detail_memory_usage_format,
                    Formatting.formatBytes(memUsed),
                    Formatting.formatBytes(memTotal),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Formatting.usageRatio(memUsed, memTotal)?.let { ratio ->
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val load = serviceInfo?.loadAverage
        if (load != null) {
            // 解析后的 1/5/15 分钟负载均值，而非原始 loadavg 字符串
            LoadAverageRow(Formatting.formatLoadAverage(load))
        } else if (isServiceInfoLoading) {
            // 负载仅实时接口有值，加载期间同行显示骨架块，避免加载前后行数变化
            LoadAverageRow(value = null, isValueLoading = true)
        }
    }
}

@Composable
private fun PowerActionConfirmDialog(
    action: PowerAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, message) = when (action) {
        PowerAction.START ->
            stringResource(R.string.confirm_start_title) to stringResource(R.string.confirm_start_message)
        PowerAction.STOP ->
            stringResource(R.string.confirm_stop_title) to stringResource(R.string.confirm_stop_message)
        PowerAction.RESTART ->
            stringResource(R.string.confirm_restart_title) to stringResource(R.string.confirm_restart_message)
        PowerAction.KILL ->
            stringResource(R.string.confirm_kill_title) to stringResource(R.string.confirm_kill_message)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/**
 * 负载均值行：标签旁提供说明 tip，点击切换显示/隐藏，长按也可唤出，
 * 帮助理解负载均值的含义。tip 使用持久化状态，不会因滚动/失焦自动关闭，
 * 方便阅读，需再次点击收起。
 *
 * material3 1.4 的 [TooltipBox] 内置手势仅处理长按/悬停，这里通过
 * [TooltipBox.enableUserInput] 关闭内置手势，改用 combinedClickable
 * 自行控制，避免点击与内置长按手势相互干扰。
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoadAverageRow(
    value: String?,
    isValueLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // isPersistent：非持久化 tip 会在指针取消/失焦时自动 dismiss（如滚动页面），
    // 持久化后只能由用户主动收起，保证有足够时间阅读
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(),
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
                        // 点击切换 tip 显隐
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = stringResource(R.string.detail_load_average_tip),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (value == null) {
            if (isValueLoading) {
                SkeletonPlaceholder(Modifier.fillMaxWidth(0.4f), height = 14.dp)
            }
        } else {
            Text(text = value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * 信息行：左标签、右值。值为空且 [isValueLoading] 为 true 时，
 * 右侧同行显示呼吸骨架块，保证加载前后行数与行高一致，避免内容跳动。
 */
@Composable
private fun InfoRow(
    label: String,
    value: String?,
    isValueLoading: Boolean = false,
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
        if (value == null) {
            if (isValueLoading) {
                SkeletonPlaceholder(Modifier.fillMaxWidth(0.4f), height = 14.dp)
            }
        } else {
            Text(text = value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorState(message: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = message, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun statusLabel(status: InstanceStatus?): String = when (status) {
    InstanceStatus.RUNNING -> stringResource(R.string.status_running)
    InstanceStatus.STOPPED -> stringResource(R.string.status_stopped)
    InstanceStatus.SUSPENDED -> stringResource(R.string.status_suspended)
    else -> stringResource(R.string.status_unknown)
}

@Preview(showBackground = true)
@Composable
private fun InstanceDetailPreview() {
    KiwiPocketTheme {
        InstanceDetail(
            uiState = InstanceDetailUiState(
                instance = VpsInstance(
                    id = 1, nickname = "Tokyo VPS", veid = "1234567", createdAt = 0L,
                ),
                cachedInfo = ServiceInfo(
                    hostname = "demo-vps",
                    vmType = "kvm",
                    mainIp = "198.51.100.100",
                    dataUsedBytes = 32_212_254_720,
                    monthlyDataQuotaBytes = 1_073_741_824_000,
                    dataNextResetEpochSeconds = 1_767_225_600,
                    loadAverage = LoadAverage(0.42f, 0.35f, 0.30f),
                    memoryTotalBytes = 1_073_741_824,
                    memoryUsedBytes = 402_653_184,
                    status = InstanceStatus.RUNNING,
                ),
                liveInfo = ServiceInfo(
                    hostname = "demo-vps",
                    status = InstanceStatus.RUNNING,
                    loadAverage = LoadAverage(0.42f, 0.35f, 0.30f),
                    memoryTotalBytes = 1_073_741_824,
                    memoryUsedBytes = 402_653_184,
                ),
                isLoading = false,
            ),
            onBack = {},
            onRefresh = {},
            onPowerAction = {},
        )
    }
}