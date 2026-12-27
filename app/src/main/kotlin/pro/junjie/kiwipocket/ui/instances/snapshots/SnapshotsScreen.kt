package pro.junjie.kiwipocket.ui.instances.snapshots

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.Backup
import pro.junjie.kiwipocket.domain.model.Snapshot
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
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
    var showCreateDialog by remember { mutableStateOf(false) }
    var createDescription by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Snapshot?>(null) }
    var pendingRestore by remember { mutableStateOf<Snapshot?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importVeid by remember { mutableStateOf("") }
    var importToken by remember { mutableStateOf("") }
    var pendingCopyBackup by remember { mutableStateOf<Backup?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.snapshots_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isActing) {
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
                uiState.isLoading && uiState.snapshots.isEmpty() && uiState.backups.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null &&
                    uiState.snapshots.isEmpty() &&
                    uiState.backups.isEmpty() -> {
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
                        if (uiState.isActing) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                            )
                        }

                        uiState.lastAction?.let { action ->
                            BannerCard(
                                message = stringResource(actionSuccessMessageRes(action)),
                                tone = BannerTone.SUCCESS,
                            )
                            LaunchedEffect(action) { onConsumeLastAction() }
                        }

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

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

                        BackupsSection(
                            backups = uiState.backups,
                            isActing = uiState.isActing,
                            onCopyClick = { pendingCopyBackup = it },
                        )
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.snapshot_create_hint))
                    OutlinedTextField(
                        value = createDescription,
                        onValueChange = { createDescription = it },
                        label = { Text(stringResource(R.string.snapshot_description_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.snapshot_import_hint))
                    OutlinedTextField(
                        value = importVeid,
                        onValueChange = { importVeid = it },
                        label = { Text(stringResource(R.string.snapshot_import_veid_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = importToken,
                        onValueChange = { importToken = it },
                        label = { Text(stringResource(R.string.snapshot_import_token_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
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
                Button(
                    onClick = {
                        pendingRestore = null
                        onRestore(snapshot.fileName)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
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
                Button(
                    onClick = {
                        pendingDelete = null
                        onDelete(snapshot.fileName)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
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
                Button(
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
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.snapshots_section_title),
        icon = KiwiIcons.Snapshots,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onCreateClick,
                enabled = !isActing,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.snapshot_create),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(
                onClick = onImportClick,
                enabled = !isActing,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.snapshot_import),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (snapshots.isEmpty()) {
            Text(
                text = stringResource(R.string.snapshots_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }
        snapshots.forEach { snapshot ->
            SnapshotItemCard(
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

@Composable
private fun SnapshotItemCard(
    snapshot: Snapshot,
    isActing: Boolean,
    onDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onToggleStickyClick: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = snapshot.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (snapshot.sticky) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = KiwiIcons.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.snapshot_sticky_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            snapshot.description?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onToggleStickyClick,
                    enabled = !isActing,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (snapshot.sticky) R.string.snapshot_unsticky else R.string.snapshot_sticky,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                OutlinedButton(
                    onClick = onExportClick,
                    enabled = !isActing,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.snapshot_export),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onRestoreClick,
                    enabled = !isActing,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.snapshot_restore),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(
                    onClick = onDeleteClick,
                    enabled = !isActing,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupsSection(
    backups: List<Backup>,
    isActing: Boolean,
    onCopyClick: (Backup) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.backups_section_title),
        icon = KiwiIcons.Storage,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        if (backups.isEmpty()) {
            Text(
                text = stringResource(R.string.backups_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }
        backups.forEach { backup ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (backup.os != null) {
                            Text(
                                text = backup.os,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        val meta =
                            listOfNotNull(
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
                    }
                    FilledTonalButton(
                        onClick = { onCopyClick(backup) },
                        enabled = !isActing,
                    ) {
                        Text(stringResource(R.string.backup_copy_to_snapshot))
                    }
                }
            }
        }
    }
}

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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.snapshot_export_hint))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = token,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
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

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun SnapshotsPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Snapshots(
            uiState =
                SnapshotsUiState(
                    isLoading = false,
                    snapshots =
                        listOf(
                            Snapshot(
                                fileName = "snapshot-2026-01-01_12-00.tar.gz",
                                os = "debian-12",
                                description = "重装系统前完整备份",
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
