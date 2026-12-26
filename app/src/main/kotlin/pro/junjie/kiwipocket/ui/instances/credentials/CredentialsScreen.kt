package pro.junjie.kiwipocket.ui.instances.credentials

import android.content.ClipData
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
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun CredentialsScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CredentialsViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Credentials(
        uiState = uiState,
        onUpdateSshKeys = viewModel::updateSshKeys,
        onResetRootPassword = viewModel::resetRootPassword,
        onConsumeKeysUpdated = viewModel::consumeKeysUpdated,
        onConsumeNewPassword = viewModel::consumeNewPassword,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 凭证管理页：SSH 密钥查看 / 更新 + root 密码重置。
 *
 * 安全说明：页面上展示的密钥与新密码均为敏感凭证，仅在内存中一次性展示，
 * 不写入日志、不持久化；网络层由 MaskingHttpLogger 脱敏。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Credentials(
    uiState: CredentialsUiState,
    onUpdateSshKeys: (String) -> Unit,
    onResetRootPassword: () -> Unit,
    onConsumeKeysUpdated: () -> Unit,
    onConsumeNewPassword: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var keysInput by remember { mutableStateOf("") }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // 更新成功后清空输入框；“更新成功”提示保留到用户再次编辑时清除
    LaunchedEffect(uiState.keysUpdated) {
        if (uiState.keysUpdated) {
            keysInput = ""
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.credentials_title)) },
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
                uiState.isLoading && uiState.sshKeys == null -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.sshKeys == null -> {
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
                        SshKeysSection(
                            sshKeys = uiState.sshKeys,
                            keysInput = keysInput,
                            onKeysInputChange = {
                                keysInput = it
                                if (it.isNotBlank()) onConsumeKeysUpdated()
                            },
                            isUpdating = uiState.isUpdatingKeys,
                            keysUpdated = uiState.keysUpdated,
                            onUpdateClick = { showUpdateConfirm = true },
                        )

                        HorizontalDivider()

                        RootPasswordSection(
                            newPassword = uiState.newPassword,
                            isResetting = uiState.isResettingPassword,
                            onResetClick = { showResetConfirm = true },
                            onConsumeNewPassword = onConsumeNewPassword,
                        )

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

    if (showUpdateConfirm) {
        AlertDialog(
            onDismissRequest = { showUpdateConfirm = false },
            title = { Text(stringResource(R.string.credentials_confirm_update_title)) },
            text = { Text(stringResource(R.string.credentials_confirm_update_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUpdateConfirm = false
                        onUpdateSshKeys(keysInput)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.credentials_confirm_reset_title)) },
            text = { Text(stringResource(R.string.credentials_confirm_reset_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetRootPassword()
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SshKeysSection(
    sshKeys: SshKeysInfo?,
    keysInput: String,
    onKeysInputChange: (String) -> Unit,
    isUpdating: Boolean,
    keysUpdated: Boolean,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.credentials_ssh_keys_title),
            style = MaterialTheme.typography.titleSmall,
        )
        // 实例级（per-VM）密钥始终优先于账户级密钥，排在最前
        SshKeyRow(
            label = stringResource(R.string.credentials_vm_keys),
            fullKeys = sshKeys?.preferredKeys,
            displayKeys = sshKeys?.shortenedPreferredKeys,
        )
        SshKeyRow(
            label = stringResource(R.string.credentials_veid_keys),
            fullKeys = sshKeys?.veidKeys,
            displayKeys = sshKeys?.shortenedVeidKeys,
        )
        SshKeyRow(
            label = stringResource(R.string.credentials_user_keys),
            fullKeys = sshKeys?.userKeys,
            displayKeys = sshKeys?.shortenedUserKeys,
        )
        Text(
            text = stringResource(R.string.credentials_keys_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (keysUpdated) {
            Text(
                text = stringResource(R.string.credentials_keys_updated),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        OutlinedTextField(
            value = keysInput,
            onValueChange = onKeysInputChange,
            label = { Text(stringResource(R.string.credentials_update_keys_label)) },
            enabled = !isUpdating,
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onUpdateClick,
                enabled = keysInput.isNotBlank() && !isUpdating,
            ) {
                Text(stringResource(R.string.credentials_update_keys))
            }
            if (isUpdating) {
                CircularProgressIndicator()
            }
        }
    }
}

/**
 * 单组 SSH 密钥行：标签 + 展示值（优先使用服务端缩短版本，避免长密钥撑爆布局），
 * 复制按钮始终复制完整密钥；未配置时显示占位文案。
 */
@Composable
private fun SshKeyRow(
    label: String,
    fullKeys: String?,
    displayKeys: String?,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val emptyText = stringResource(R.string.credentials_keys_empty)
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = displayKeys ?: fullKeys ?: emptyText,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
        }
        if (!fullKeys.isNullOrBlank()) {
            TextButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("KiwiPocket", fullKeys)),
                        )
                    }
                },
            ) {
                Text(stringResource(R.string.action_copy))
            }
        }
    }
}

@Composable
private fun RootPasswordSection(
    newPassword: String?,
    isResetting: Boolean,
    onResetClick: () -> Unit,
    onConsumeNewPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.credentials_root_password_title),
            style = MaterialTheme.typography.titleSmall,
        )
        // 重置会使旧密码立即失效，属危险操作：错误色按钮 + 二次确认
        OutlinedButton(
            onClick = onResetClick,
            enabled = !isResetting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.credentials_reset_password),
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (isResetting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator()
                Text(
                    text = stringResource(R.string.credentials_resetting),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        newPassword?.let { password ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.credentials_new_password),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = password,
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                clipboard.setClipEntry(
                                    ClipEntry(ClipData.newPlainText("KiwiPocket", password)),
                                )
                            }
                        },
                    ) {
                        Text(stringResource(R.string.action_copy))
                    }
                }
                Text(
                    text = stringResource(R.string.credentials_password_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onConsumeNewPassword) {
                    Text(stringResource(R.string.credentials_dismiss_password))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CredentialsPreview() {
    KiwiPocketTheme {
        Credentials(
            uiState =
                CredentialsUiState(
                    isLoading = false,
                    sshKeys =
                        SshKeysInfo(
                            preferredKeys = "ssh-rsa AAAAB3NzaC1yc2EAAA... root@demo-vps",
                            veidKeys = "ssh-rsa AAAAB3NzaC1yc2EAAADemoVeid demo@account",
                            userKeys = "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIDemoUser demo@laptop",
                            shortenedPreferredKeys = "ssh-rsa AAAAB3…",
                            shortenedVeidKeys = "ssh-rsa AAAAB3…",
                            shortenedUserKeys = "ssh-ed25519 AAAAC3…",
                        ),
                    newPassword = "mock-new-password",
                ),
            onUpdateSshKeys = {},
            onResetRootPassword = {},
            onConsumeKeysUpdated = {},
            onConsumeNewPassword = {},
            onBack = {},
        )
    }
}