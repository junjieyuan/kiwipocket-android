package pro.junjie.kiwipocket.ui.instances.snapshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.util.Formatting

@Composable
fun SnapshotsScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SnapshotsViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Snapshots(
        uiState = uiState,
        onCreate = viewModel::createSnapshot,
        onDelete = viewModel::deleteSnapshot,
        onRestore = viewModel::restoreSnapshot,
        onToggleSticky = viewModel::toggleSticky,
        onExport = viewModel::exportSnapshot,
        onImport = viewModel::importSnapshot,
        onCopyBackup = viewModel::copyBackupToSnapshot,
        onRefresh = viewModel::refresh,
        onConsumeLastAction = viewModel::consumeLastAction,
        onConsumeExportToken = viewModel::consumeExportToken,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 快照与备份页：快照列表（创建 / 恢复 / 置顶 / 导出 / 删除 / 跨实例导入）
 * 与自动备份列表（转为快照）。
 *
 * 恢复快照会覆盖全部数据，删除不可撤销，均需二次确认。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Snapshots(
    uiState: SnapshotsUiState,
    onCreate: (String?) -> Unit,
    onDelete: (String) -> Unit,
    onRestore: (String) -> Unit,
    onToggleSticky: (String, Boolean) -> Unit,
    onExport: (String) -> Unit,
    onImport: (String, String) -> Unit,
    onCopyBackup: (String) -> Unit,
    onRefresh: () -> Unit,
    onConsumeLastAction: () -> Unit,
    onConsumeExportToken: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 待确认 / 待输入的操作状态（null 表示无对话框）
    var showCreateDialog by remember { mutableStateOf(false) }
    var createDescription by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Snapshot?>(null) }
    var pendingRestore by remember { mutableStateOf<Snapshot?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importVeid by remember { mutableStateOf("") }
    var importToken by remember { mutableStateOf("") }
    var pendingCopyBackup by remember { mutableStateOf<Backup?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.snapshots_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(onClick = onRefresh, enabled = !uiState.isActing) {
                        Text(stringResource(R.string.action_refresh))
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
                uiState.isLoading && uiState.snapshots.isEmpty() && uiState.backups.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null &&
                    uiState.snapshots.isEmpty() &&
                    uiState.backups.isEmpty() -> {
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
                        SnapshotsSection(
                            snapshots = uiState.snapshots,
                            isActing = uiState.isActing,
                            onCreateClick = {
                                createDescription = ""
                                showCreateDialog = true
                            },
                            onImportClick = {
                                importVeid = ""
                                importToken = ""
                                showImportDialog = true
                            },
                            onDeleteClick = { pendingDelete = it },
                            onRestoreClick = { pendingRestore = it },
                            onToggleStickyClick = { snapshot ->
                                onToggleSticky(snapshot.fileName, !snapshot.sticky)
                            },
                            onExportClick = onExport,
                        )

                        HorizontalDivider()

                        BackupsSection(
                            backups = uiState.backups,
                            isActing = uiState.isActing,
                            onCopyClick = { pendingCopyBackup = it },
                        )

                        uiState.lastAction?.let { action ->
                            Text(
                                text = stringResource(actionSuccessMessageRes(action)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LaunchedEffect(action) { onConsumeLastAction() }
                        }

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

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.snapshot_create_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.snapshot_create_hint))
                    OutlinedTextField(
                        value = createDescription,
                        onValueChange = { createDescription = it },
                        label = { Text(stringResource(R.string.snapshot_description_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        onCreate(createDescription)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(stringResource(R.string.snapshot_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.snapshot_import_hint))
                    OutlinedTextField(
                        value = importVeid,
                        onValueChange = { importVeid = it },
                        label = { Text(stringResource(R.string.snapshot_import_veid_label)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = importToken,
                        onValueChange = { importToken = it },
                        label = { Text(stringResource(R.string.snapshot_import_token_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImportDialog = false
                        onImport(importVeid, importToken)
                    },
                    enabled = importVeid.isNotBlank() && importToken.isNotBlank(),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingRestore?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.snapshot_confirm_restore_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.snapshot_confirm_restore_message,
                        snapshot.fileName,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestore = null
                        onRestore(snapshot.fileName)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingDelete?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.snapshot_confirm_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.snapshot_confirm_delete_message,
                        snapshot.fileName,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDelete(snapshot.fileName)
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingCopyBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingCopyBackup = null },
            title = { Text(stringResource(R.string.backup_confirm_copy_title)) },
            text = { Text(stringResource(R.string.backup_confirm_copy_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingCopyBackup = null
                        onCopyBackup(backup.backupToken)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCopyBackup = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    uiState.exportToken?.let { token ->
        ExportTokenDialog(
            token = token,
            onDismiss = onConsumeExportToken,
        )
    }
}

/** 快照区：创建 / 导入入口 + 快照卡片列表。 */
@Composable
private fun SnapshotsSection(
    snapshots: List<Snapshot>,
    isActing: Boolean,
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
    onDeleteClick: (Snapshot) -> Unit,
    onRestoreClick: (Snapshot) -> Unit,
    onToggleStickyClick: (Snapshot) -> Unit,
    onExportClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.snapshots_section_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onCreateClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.snapshot_create))
            }
            OutlinedButton(
                onClick = onImportClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.snapshot_import))
            }
        }
        if (snapshots.isEmpty()) {
            Text(
                text = stringResource(R.string.snapshots_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        snapshots.forEach { snapshot ->
            SnapshotCard(
                snapshot = snapshot,
                isActing = isActing,
                onDeleteClick = { onDeleteClick(snapshot) },
                onRestoreClick = { onRestoreClick(snapshot) },
                onToggleStickyClick = { onToggleStickyClick(snapshot) },
                onExportClick = { onExportClick(snapshot.fileName) },
            )
        }
    }
}

/** 单个快照卡片：元信息 + 恢复 / 置顶 / 导出 / 删除操作。 */
@Composable
private fun SnapshotCard(
    snapshot: Snapshot,
    isActing: Boolean,
    onDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onToggleStickyClick: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = snapshot.fileName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (snapshot.sticky) {
                Text(
                    text = stringResource(R.string.snapshot_sticky_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        val meta =
            listOfNotNull(
                snapshot.os,
                snapshot.sizeBytes?.let { Formatting.formatBytes(it) },
                snapshot.purgesInDays?.let {
                    stringResource(R.string.snapshot_purges_in_format, it.toString())
                },
            ).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        snapshot.description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 恢复会覆盖全部数据：危险操作，错误色标识
            OutlinedButton(
                onClick = onRestoreClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.snapshot_restore),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            OutlinedButton(
                onClick = onToggleStickyClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text =
                        stringResource(
                            if (snapshot.sticky) {
                                R.string.snapshot_unsticky
                            } else {
                                R.string.snapshot_sticky
                            },
                        ),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onExportClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.snapshot_export))
            }
            OutlinedButton(
                onClick = onDeleteClick,
                enabled = !isActing,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** 自动备份区：备份卡片列表（可转为快照）。 */
@Composable
private fun BackupsSection(
    backups: List<Backup>,
    isActing: Boolean,
    onCopyClick: (Backup) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.backups_section_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (backups.isEmpty()) {
            Text(
                text = stringResource(R.string.backups_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        backups.forEach { backup ->
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val meta =
                    listOfNotNull(
                        backup.os,
                        backup.sizeBytes?.let { Formatting.formatBytes(it) },
                        backup.timestampEpochSeconds?.let { Formatting.formatDateTime(it) },
                    ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = { onCopyClick(backup) },
                    enabled = !isActing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.backup_copy_to_snapshot))
                }
            }
        }
    }
}

/** 导出 token 展示对话框：token 仅供一次性复制，关闭后不再展示。 */
@Composable
private fun ExportTokenDialog(
    token: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.snapshot_export_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.snapshot_export_hint))
                Text(
                    text = token,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("KiwiPocket", token)),
                        )
                    }
                },
            ) { Text(stringResource(R.string.action_copy)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

/** 操作成功提示对应的字符串资源。 */
private fun actionSuccessMessageRes(action: SnapshotAction): Int =
    when (action) {
        SnapshotAction.CREATE -> R.string.snapshot_create_submitted
        SnapshotAction.DELETE -> R.string.snapshot_delete_success
        SnapshotAction.RESTORE -> R.string.snapshot_restore_submitted
        SnapshotAction.STICKY_ON -> R.string.snapshot_sticky_on_success
        SnapshotAction.STICKY_OFF -> R.string.snapshot_sticky_off_success
        SnapshotAction.EXPORT -> R.string.snapshot_export_success
        SnapshotAction.IMPORT -> R.string.snapshot_import_submitted
        SnapshotAction.COPY_BACKUP -> R.string.backup_copy_submitted
    }

@Preview(showBackground = true)
@Composable
private fun SnapshotsPreview() {
    KiwiPocketTheme {
        Snapshots(
            uiState =
                SnapshotsUiState(
                    isLoading = false,
                    snapshots =
                        listOf(
                            Snapshot(
                                fileName = "snapshot-2026-01-01_12-00.tar.gz",
                                os = "debian-12",
                                description = "重装前备份",
                                sizeBytes = 3_221_225_472,
                                sticky = false,
                                purgesInDays = 6,
                            ),
                            Snapshot(
                                fileName = "snapshot-2025-12-01_08-00.tar.gz",
                                os = "ubuntu-24.04",
                                sizeBytes = 2_147_483_648,
                                sticky = true,
                            ),
                        ),
                    backups =
                        listOf(
                            Backup(
                                backupToken = "mock-backup-token",
                                sizeBytes = 1_073_741_824,
                                os = "debian-12",
                                timestampEpochSeconds = 1_767_139_200L,
                            ),
                        ),
                ),
            onCreate = {},
            onDelete = {},
            onRestore = {},
            onToggleSticky = { _, _ -> },
            onExport = {},
            onImport = { _, _ -> },
            onCopyBackup = {},
            onRefresh = {},
            onConsumeLastAction = {},
            onConsumeExportToken = {},
            onBack = {},
        )
    }
}