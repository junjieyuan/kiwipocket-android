package pro.junjie.kiwipocket.ui.instances.migration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.MigrationInfo
import pro.junjie.kiwipocket.domain.model.MigrationLocation
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.theme.KiwiThemeDefaults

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
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.migration_title),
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
                uiState.isLoading && uiState.migrationInfo == null -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.migrationInfo == null -> {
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

                        uiState.lastMigration?.let { result ->
                            val details =
                                buildList {
                                    add(stringResource(R.string.migration_submitted))
                                    result.notificationEmail?.let {
                                        add(stringResource(R.string.migration_notify_email_format, it))
                                    }
                                    if (result.newIps.isNotEmpty()) {
                                        add(stringResource(R.string.migration_new_ips_format, result.newIps.joinToString(", ")))
                                    }
                                }.joinToString("\n")
                            BannerCard(message = details, tone = BannerTone.SUCCESS)
                            LaunchedEffect(result) { onConsumeLastMigration() }
                        }

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

                        val info = uiState.migrationInfo
                        if (info != null) {
                            val currentDesc =
                                info.locations.firstOrNull { it.code == info.currentLocation }?.description
                            SectionCard(
                                title = stringResource(R.string.migration_current_location_format, info.currentLocation ?: "—"),
                                subtitle = currentDesc,
                                icon = KiwiIcons.Location,
                            ) {}

                            SectionCard(
                                title = stringResource(R.string.migration_title),
                                icon = KiwiIcons.Migration,
                                iconTint = MaterialTheme.colorScheme.secondary,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                val targets = info.locations.filter { it.code != info.currentLocation }
                                if (targets.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.migration_no_locations),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                targets.forEach { location ->
                                    LocationItemCard(
                                        location = location,
                                        isActing = uiState.isActing,
                                        onMigrateClick = { pendingLocation = it },
                                    )
                                }
                            }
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
                Text(stringResource(R.string.migration_confirm_message, location.code))
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingLocation = null
                        onStartMigration(location)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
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

@Composable
private fun LocationItemCard(
    location: MigrationLocation,
    isActing: Boolean,
    onMigrateClick: (MigrationLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = KiwiThemeDefaults.statusColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = location.code,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    location.description?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                location.transferMultiplier?.let { mult ->
                    val isElevated = mult > 1.0
                    Surface(
                        shape = CircleShape,
                        color =
                            if (isElevated) {
                                statusColors.warningContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                    ) {
                        Text(
                            text = stringResource(R.string.migration_multiplier_format, mult.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color =
                                if (isElevated) {
                                    statusColors.onWarningContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            FilledTonalButton(
                onClick = { onMigrateClick(location) },
                enabled = !isActing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.migration_start))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MigrationPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Migration(
            uiState =
                MigrationUiState(
                    isLoading = false,
                    migrationInfo =
                        MigrationInfo(
                            currentLocation = "USCA_2",
                            locations =
                                listOf(
                                    MigrationLocation("USCA_2", "Los Angeles, CA (DC2)", 1.0),
                                    MigrationLocation("USCM_1", "Seattle, WA", 1.0),
                                    MigrationLocation("JPTYO_8", "Tokyo, Japan (Equinix)", 2.0),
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
