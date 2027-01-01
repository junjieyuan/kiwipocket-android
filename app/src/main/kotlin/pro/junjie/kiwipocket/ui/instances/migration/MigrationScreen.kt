package pro.junjie.kiwipocket.ui.instances.migration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.material3.OutlinedSecureTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
        onClone = viewModel::cloneFromExternalServer,
        onRefresh = viewModel::refresh,
        onConsumeLastMigration = viewModel::consumeLastMigration,
        onConsumeCloneSubmitted = viewModel::consumeCloneSubmitted,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Migration(
    uiState: MigrationUiState,
    onStartMigration: (MigrationLocation) -> Unit,
    onClone: (ip: String, sshPort: Int, rootPassword: String) -> Unit,
    onRefresh: () -> Unit,
    onConsumeLastMigration: () -> Unit,
    onConsumeCloneSubmitted: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingLocation by remember { mutableStateOf<MigrationLocation?>(null) }
    var pendingClone by remember { mutableStateOf<CloneRequest?>(null) }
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

                        if (uiState.isCloneSubmitted) {
                            BannerCard(
                                message = stringResource(R.string.clone_submitted),
                                tone = BannerTone.SUCCESS,
                            )
                            LaunchedEffect(Unit) { onConsumeCloneSubmitted() }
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

                        // 克隆仅 OVZ 实例支持（cloneFromExternalServer），虚拟化类型未知时不展示。
                        if (uiState.vmType == "ovz") {
                            CloneSectionCard(
                                isActing = uiState.isActing,
                                onRequestClone = { pendingClone = it },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingClone?.let { request ->
        AlertDialog(
            onDismissRequest = { pendingClone = null },
            title = { Text(stringResource(R.string.clone_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.clone_confirm_message,
                        request.ip,
                        request.sshPort,
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingClone = null
                        onClone(request.ip, request.sshPort, request.rootPassword)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingClone = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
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

/** 克隆请求参数（外部服务器 IP / SSH 端口 / root 密码）。 */
internal data class CloneRequest(
    val ip: String,
    val sshPort: Int,
    val rootPassword: String,
)

/**
 * 「从外部服务器克隆」区（仅 OVZ 实例展示）：收集远程服务器信息，
 * 输入合法后才允许发起；破坏性确认弹窗由外层统一处理。
 */
@Composable
private fun CloneSectionCard(
    isActing: Boolean,
    onRequestClone: (CloneRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ip by remember { mutableStateOf("") }
    var sshPort by remember { mutableStateOf("22") }
    val rootPasswordState = rememberTextFieldState()
    val rootPassword = rootPasswordState.text.toString()
    val port = sshPort.trim().toIntOrNull()
    val isInputValid =
        ip.isNotBlank() && port != null && port in 1..65535 && rootPassword.isNotEmpty()

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.clone_section_title),
        subtitle = stringResource(R.string.clone_section_hint),
        icon = KiwiIcons.Migration,
        iconTint = MaterialTheme.colorScheme.error,
        iconContainerColor = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
    ) {
        OutlinedTextField(
            value = ip,
            onValueChange = { ip = it },
            label = { Text(stringResource(R.string.clone_ip_label)) },
            singleLine = true,
            enabled = !isActing,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = sshPort,
            onValueChange = { sshPort = it },
            label = { Text(stringResource(R.string.clone_ssh_port_label)) },
            singleLine = true,
            enabled = !isActing,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedSecureTextField(
            state = rootPasswordState,
            label = { Text(stringResource(R.string.clone_password_label)) },
            enabled = !isActing,
            shape = MaterialTheme.shapes.medium,
            textObfuscationMode = TextObfuscationMode.Hidden,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onRequestClone(
                    CloneRequest(
                        ip = ip.trim(),
                        sshPort = port ?: 22,
                        rootPassword = rootPassword,
                    ),
                )
            },
            enabled = !isActing && isInputValid,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.clone_button))
        }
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
            onClone = { _, _, _ -> },
            onRefresh = {},
            onConsumeLastMigration = {},
            onConsumeCloneSubmitted = {},
            onBack = {},
        )
    }
}
