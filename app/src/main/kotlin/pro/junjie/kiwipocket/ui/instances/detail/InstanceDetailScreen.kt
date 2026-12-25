package pro.junjie.kiwipocket.ui.instances.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
        onLiveModeChange = viewModel::setLiveMode,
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
    onLiveModeChange: (Boolean) -> Unit = {},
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
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = !uiState.isActionInProgress,
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                    IconButton(onClick = onRefresh, enabled = !uiState.isActionInProgress) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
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
                    DetailContent(
                        veid = uiState.instance?.veid.orEmpty(),
                        serviceInfo = uiState.serviceInfo,
                        isActionInProgress = uiState.isActionInProgress,
                        isLiveMode = uiState.isLiveMode,
                        errorMessage = uiState.errorMessage,
                        onPowerAction = { pendingAction = it },
                        onLiveModeChange = onLiveModeChange,
                        onReinstallClick = onReinstallClick,
                        modifier = Modifier.fillMaxSize(),
                    )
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
    isLiveMode: Boolean,
    errorMessage: String?,
    onPowerAction: (PowerAction) -> Unit,
    onLiveModeChange: (Boolean) -> Unit,
    onReinstallClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LiveModeRow(
            enabled = isLiveMode,
            onCheckedChange = onLiveModeChange,
        )
        HorizontalDivider()
        StatusSection(serviceInfo = serviceInfo, veid = veid)
        HorizontalDivider()
        ResourceUsageSection(serviceInfo = serviceInfo)
        HorizontalDivider()
        PowerActionSection(
            isActionInProgress = isActionInProgress,
            onPowerAction = onPowerAction,
        )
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

/** 实时数据开关：开启后改用 getLiveServiceInfo，可获取运行状态 / 内存 / 负载，但耗时较长。 */
@Composable
private fun LiveModeRow(
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.detail_live_mode),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.detail_live_mode_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StatusSection(serviceInfo: ServiceInfo?, veid: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        InfoRow(stringResource(R.string.detail_status), statusLabel(serviceInfo?.status))
        serviceInfo?.hostname?.let { InfoRow(stringResource(R.string.detail_hostname), it) }
        serviceInfo?.mainIp?.let { InfoRow(stringResource(R.string.detail_ip), it) }
        InfoRow(stringResource(R.string.detail_veid), veid)
    }
}

@Composable
private fun ResourceUsageSection(serviceInfo: ServiceInfo?, modifier: Modifier = Modifier) {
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
        if (memUsed != null || memTotal != null) {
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
        serviceInfo?.loadAverage?.let {
            InfoRow(stringResource(R.string.detail_load_average), it)
        }
    }
}

@Composable
private fun PowerActionSection(
    isActionInProgress: Boolean,
    onPowerAction: (PowerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_power_actions),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onPowerAction(PowerAction.START) },
                enabled = !isActionInProgress,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.action_start))
            }
            OutlinedButton(
                onClick = { onPowerAction(PowerAction.STOP) },
                enabled = !isActionInProgress,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.action_stop))
            }
            OutlinedButton(
                onClick = { onPowerAction(PowerAction.RESTART) },
                enabled = !isActionInProgress,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.action_restart))
            }
        }
        // 强制关机：危险操作，错误色 + 更重的确认文案，仅限实例卡死时使用
        TextButton(
            onClick = { onPowerAction(PowerAction.KILL) },
            enabled = !isActionInProgress,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_force_stop),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (isActionInProgress) {
            Text(
                text = stringResource(R.string.detail_action_in_progress),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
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
                serviceInfo = ServiceInfo(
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
                isLoading = false,
            ),
            onBack = {},
            onRefresh = {},
            onPowerAction = {},
        )
    }
}