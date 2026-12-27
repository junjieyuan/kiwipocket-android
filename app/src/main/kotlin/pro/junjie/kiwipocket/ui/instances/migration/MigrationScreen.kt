package pro.junjie.kiwipocket.ui.instances.migration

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationLocation
import pro.junjie.kiwipocket.domain.model.MigrationResult
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun MigrationScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MigrationViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Migration(
        uiState = uiState,
        onStartMigration = viewModel::startMigration,
        onRefresh = viewModel::refresh,
        onConsumeLastMigration = viewModel::consumeLastMigration,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 迁移页：当前地点 + 可迁移地点列表（含描述与传输倍率）。
 *
 * 迁移会替换实例所有 IPv4 地址，启动前需二次确认。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Migration(
    uiState: MigrationUiState,
    onStartMigration: (MigrationLocation) -> Unit,
    onRefresh: () -> Unit,
    onConsumeLastMigration: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingLocation by remember { mutableStateOf<MigrationLocation?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.migration_title)) },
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
                uiState.isLoading && uiState.migrationInfo == null -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.migrationInfo == null -> {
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
                        val info = uiState.migrationInfo
                        if (info != null) {
                            Text(
                                text = stringResource(R.string.migration_current_location_format, info.currentLocation ?: "—"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            val targets = info.locations.filter { it.code != info.currentLocation }
                            if (targets.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.migration_no_locations),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            targets.forEach { location ->
                                LocationCard(
                                    location = location,
                                    isActing = uiState.isActing,
                                    onMigrateClick = { pendingLocation = it },
                                )
                            }
                        }

                        uiState.lastMigration?.let { result ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.migration_submitted),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                result.notificationEmail?.let {
                                    Text(
                                        text = stringResource(R.string.migration_notify_email_format, it),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (result.newIps.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.migration_new_ips_format, result.newIps.joinToString(", ")),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            LaunchedEffect(result) { onConsumeLastMigration() }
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

    pendingLocation?.let { location ->
        AlertDialog(
            onDismissRequest = { pendingLocation = null },
            title = { Text(stringResource(R.string.migration_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.migration_confirm_message,
                        location.code,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingLocation = null
                        onStartMigration(location)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingLocation = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** 单个目标地点卡片：代码 + 描述 + 传输倍率 + 迁移按钮（危险操作，错误色）。 */
@Composable
private fun LocationCard(
    location: MigrationLocation,
    isActing: Boolean,
    onMigrateClick: (MigrationLocation) -> Unit,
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
                text = location.code,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            location.transferMultiplier?.let {
                Text(
                    text = stringResource(R.string.migration_multiplier_format, it.toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        location.description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = { onMigrateClick(location) },
            enabled = !isActing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.migration_start),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MigrationPreview() {
    KiwiPocketTheme {
        Migration(
            uiState =
                MigrationUiState(
                    isLoading = false,
                    migrationInfo =
                        MigrationInfo(
                            currentLocation = "USCA_2",
                            locations =
                                listOf(
                                    MigrationLocation("USCA_2", "Los Angeles, CA", 1.0),
                                    MigrationLocation("USCM_1", "Seattle, WA", 1.0),
                                    MigrationLocation("EUSH_1", "Salt Lake City, UT", 2.0),
                                ),
                        ),
                ),
            onStartMigration = {},
            onRefresh = {},
            onConsumeLastMigration = {},
            onBack = {},
        )
    }
}