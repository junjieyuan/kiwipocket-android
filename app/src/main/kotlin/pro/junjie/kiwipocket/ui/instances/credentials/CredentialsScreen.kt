package pro.junjie.kiwipocket.ui.instances.credentials

import android.content.ClipData
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.SshKeysInfo
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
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
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(R.string.action_copied)

    LaunchedEffect(uiState.keysUpdated) {
        if (uiState.keysUpdated) {
            keysInput = ""
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.credentials_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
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
                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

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
                            onCopied = {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(copiedMsg)
                                }
                            },
                        )

                        RootPasswordSection(
                            newPassword = uiState.newPassword,
                            isResetting = uiState.isResettingPassword,
                            onResetClick = { showResetConfirm = true },
                            onConsumeNewPassword = onConsumeNewPassword,
                            onCopied = {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(copiedMsg)
                                }
                            },
                        )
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
                Button(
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
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetRootPassword()
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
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
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.credentials_ssh_keys_title),
        icon = KiwiIcons.Key,
    ) {
        SshKeyItem(
            label = stringResource(R.string.credentials_vm_keys),
            fullKeys = sshKeys?.preferredKeys,
            displayKeys = sshKeys?.shortenedPreferredKeys,
            onCopied = onCopied,
        )
        SshKeyItem(
            label = stringResource(R.string.credentials_veid_keys),
            fullKeys = sshKeys?.veidKeys,
            displayKeys = sshKeys?.shortenedVeidKeys,
            onCopied = onCopied,
        )
        SshKeyItem(
            label = stringResource(R.string.credentials_user_keys),
            fullKeys = sshKeys?.userKeys,
            displayKeys = sshKeys?.shortenedUserKeys,
            onCopied = onCopied,
        )

        BannerCard(
            message = stringResource(R.string.credentials_keys_hint),
            tone = BannerTone.INFO,
        )

        if (keysUpdated) {
            BannerCard(
                message = stringResource(R.string.credentials_keys_updated),
                tone = BannerTone.SUCCESS,
            )
        }

        OutlinedTextField(
            value = keysInput,
            onValueChange = onKeysInputChange,
            label = { Text(stringResource(R.string.credentials_update_keys_label)) },
            enabled = !isUpdating,
            minLines = 3,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )

        if (isUpdating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
        }

        Button(
            onClick = onUpdateClick,
            enabled = keysInput.isNotBlank() && !isUpdating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.credentials_update_keys))
        }
    }
}

@Composable
private fun SshKeyItem(
    label: String,
    fullKeys: String?,
    displayKeys: String?,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val emptyText = stringResource(R.string.credentials_keys_empty)
    val hasKey = !fullKeys.isNullOrBlank()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = displayKeys ?: fullKeys ?: emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = if (hasKey) FontFamily.Monospace else FontFamily.Default,
                    color =
                        if (hasKey) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                )
            }
            if (hasKey) {
                IconButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(
                                ClipEntry(ClipData.newPlainText("KiwiPocket", fullKeys)),
                            )
                            onCopied()
                        }
                    },
                ) {
                    Icon(
                        imageVector = KiwiIcons.Copy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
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
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.credentials_root_password_title),
        icon = KiwiIcons.Shield,
        iconTint = MaterialTheme.colorScheme.onErrorContainer,
        iconContainerColor = MaterialTheme.colorScheme.errorContainer,
    ) {
        newPassword?.let { password ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.credentials_new_password),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = password,
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    clipboard.setClipEntry(
                                        ClipEntry(ClipData.newPlainText("KiwiPocket", password)),
                                    )
                                    onCopied()
                                }
                            },
                        ) {
                            Icon(KiwiIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_copy))
                        }
                    }
                    BannerCard(
                        message = stringResource(R.string.credentials_password_warning),
                        tone = BannerTone.WARNING,
                    )
                    TextButton(
                        onClick = onConsumeNewPassword,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(stringResource(R.string.credentials_dismiss_password))
                    }
                }
            }
        }

        if (isResetting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.credentials_resetting),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        OutlinedButton(
            onClick = onResetClick,
            enabled = !isResetting,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.credentials_reset_password),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 920)
@Composable
private fun CredentialsPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Credentials(
            uiState =
                CredentialsUiState(
                    isLoading = false,
                    sshKeys =
                        SshKeysInfo(
                            preferredKeys = "ssh-rsa AAAAB3NzaC1yc2EAAA... root@demo-vps",
                            veidKeys = "ssh-rsa AAAAB3NzaC1yc2EAAADemoVeid demo@account",
                            userKeys = null,
                            shortenedPreferredKeys = "ssh-rsa AAAAB3… root@demo-vps",
                            shortenedVeidKeys = "ssh-rsa AAAAB3… demo@account",
                            shortenedUserKeys = null,
                        ),
                    newPassword = "kW9#mP2xL8qR",
                ),
            onUpdateSshKeys = {},
            onResetRootPassword = {},
            onConsumeKeysUpdated = {},
            onConsumeNewPassword = {},
            onBack = {},
        )
    }
}
