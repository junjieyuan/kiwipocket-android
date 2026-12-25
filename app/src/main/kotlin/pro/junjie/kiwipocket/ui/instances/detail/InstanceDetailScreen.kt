package pro.junjie.kiwipocket.ui.instances.detail

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.InstanceStatus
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
                    // 低频/危险操作（编辑、删除、开关机/重启）统一收入溢出菜单，避免误触
                    DetailOverflowMenu(
                        isActionInProgress = uiState.isActionInProgress,
                        onEditClick = onEditClick,
                        onDeleteClick = { showDeleteDialog = true },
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
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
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
                            isLiveLoading = uiState.isLiveLoading,
                            liveError = uiState.liveError,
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
    isLiveLoading: Boolean,
    liveError: String?,
    errorMessage: String?,
    onReinstallClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusSection(serviceInfo = serviceInfo, veid = veid, isLiveLoading = isLiveLoading)
        if (isActionInProgress) {
            Text(
                text = stringResource(R.string.detail_action_in_progress),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        ResourceUsageSection(serviceInfo = serviceInfo, isLiveLoading = isLiveLoading)
        liveError?.let {
            Text(
                text = stringResource(R.string.detail_live_error_format, it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider()
        // 危险操作用错误色文字按钮标识（material3 1.4 已移除 OutlinedButtonDefaults）
        TextButton(
            onClick = onReinstallClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.detail_reinstall),
                color = MaterialTheme.colorScheme.error,
            )
        }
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
 * 顶栏右上角溢出菜单：编辑/删除/电源操作均属低频操作，收入菜单避免主界面误触。
 * 电源操作点击后仍走 [PowerActionConfirmDialog] 二次确认，删除走确认对话框。
 */
@Composable
private fun DetailOverflowMenu(
    isActionInProgress: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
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

/** 骨架屏占位：实时字段加载期间的呼吸灰块。 */
@Composable
private fun SkeletonPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 700), repeatMode = RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier
            .height(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)),
    )
}

@Composable
private fun StatusSection(
    serviceInfo: ServiceInfo?,
    veid: String,
    isLiveLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // 缓存接口无运行状态，实时返回前显示骨架屏
        val statusText =
            if (isLiveLoading && serviceInfo?.status == InstanceStatus.UNKNOWN) {
                null
            } else {
                statusLabel(serviceInfo?.status)
            }
        InfoRow(stringResource(R.string.detail_status), statusText)
        if (statusText == null) {
            SkeletonPlaceholder(Modifier.width(64.dp))
        }
        serviceInfo?.hostname?.let { InfoRow(stringResource(R.string.detail_hostname), it) }
        serviceInfo?.mainIp?.let { InfoRow(stringResource(R.string.detail_ip), it) }
        InfoRow(stringResource(R.string.detail_veid), veid)
    }
}

@Composable
private fun ResourceUsageSection(
    serviceInfo: ServiceInfo?,
    isLiveLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_resource_usage),
            style = MaterialTheme.typography.titleSmall,
        )
        val used = serviceInfo?.dataUsedBytes
        val quota = serviceInfo?.monthlyDataQuotaBytes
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
        Text(
            text = stringResource(
                R.string.detail_data_reset_format,
                Formatting.formatDate(serviceInfo?.dataNextResetEpochSeconds),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val memUsed = serviceInfo?.memoryUsedBytes
        val memTotal = serviceInfo?.memoryTotalBytes
        if (memUsed == null && isLiveLoading) {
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
            InfoRow(stringResource(R.string.detail_load_average), load)
        } else if (isLiveLoading) {
            // 负载仅实时接口有值，加载期间显示骨架屏
            InfoRow(stringResource(R.string.detail_load_average), null)
            SkeletonPlaceholder(Modifier.fillMaxWidth(0.3f))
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

@Composable
private fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value.orEmpty(), style = MaterialTheme.typography.bodyMedium)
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
                    loadAverage = "0.42 0.35 0.30 1/203 78947",
                    memoryTotalBytes = 1_073_741_824,
                    memoryUsedBytes = 402_653_184,
                    status = InstanceStatus.RUNNING,
                ),
                liveInfo = ServiceInfo(
                    hostname = "demo-vps",
                    status = InstanceStatus.RUNNING,
                    loadAverage = "0.42 0.35 0.30 1/203 78947",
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