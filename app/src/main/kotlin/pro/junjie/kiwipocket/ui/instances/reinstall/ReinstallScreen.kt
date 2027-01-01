package pro.junjie.kiwipocket.ui.instances.reinstall

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import pro.junjie.kiwipocket.domain.model.ReinstallResult
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.theme.KiwiThemeDefaults

@Composable
fun ReinstallScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReinstallViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Reinstall(
        uiState = uiState,
        onSelectOs = viewModel::selectOs,
        onReinstall = viewModel::reinstall,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Reinstall(
    uiState: ReinstallUiState,
    onSelectOs: (String) -> Unit,
    onReinstall: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMsg = stringResource(R.string.action_copied)

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.reinstall_title),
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
                uiState.isLoading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.templates.isEmpty() -> {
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
                        BannerCard(
                            message = stringResource(R.string.reinstall_warning_banner),
                            tone = BannerTone.WARNING,
                        )

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

                        SectionCard(
                            title = stringResource(R.string.reinstall_select_os),
                            subtitle =
                                uiState.installed?.let {
                                    stringResource(R.string.reinstall_current_os_format, it)
                                },
                            icon = KiwiIcons.Reinstall,
                            iconTint = MaterialTheme.colorScheme.onErrorContainer,
                            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = it && !uiState.isReinstalling },
                            ) {
                                OutlinedTextField(
                                    value = uiState.selectedOs.orEmpty(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.reinstall_select_os)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                    enabled = !uiState.isReinstalling,
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false },
                                ) {
                                    uiState.templates.forEach { os ->
                                        DropdownMenuItem(
                                            text = {
                                                val suffix =
                                                    if (os == uiState.installed) {
                                                        stringResource(R.string.reinstall_current_suffix)
                                                    } else {
                                                        ""
                                                    }
                                                Text(os + suffix, fontFamily = FontFamily.Monospace)
                                            },
                                            onClick = {
                                                onSelectOs(os)
                                                expanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            if (uiState.isReinstalling) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.reinstall_in_progress),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                    )
                                }
                            }

                            Button(
                                onClick = { showConfirmDialog = true },
                                enabled =
                                    uiState.selectedOs != null &&
                                        !uiState.isReinstalling &&
                                        uiState.result == null,
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                    ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(stringResource(R.string.detail_reinstall))
                            }
                        }

                        uiState.result?.let {
                            ReinstallResultCard(
                                result = it,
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
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(stringResource(R.string.reinstall_confirm_title)) },
            text = {
                Text(stringResource(R.string.reinstall_confirm_message, uiState.selectedOs.orEmpty()))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onReinstall()
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReinstallResultCard(
    result: ReinstallResult,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val statusColors = KiwiThemeDefaults.statusColors

    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.reinstall_result_title),
        icon = KiwiIcons.CheckCircle,
        iconTint = statusColors.onRunningContainer,
        iconContainerColor = statusColors.runningContainer,
    ) {
        result.rootPassword?.let { password ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reinstall_root_password),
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
            }
            BannerCard(
                message = stringResource(R.string.reinstall_password_warning),
                tone = BannerTone.WARNING,
            )
        }
        result.sshPort?.let {
            Text(
                text = stringResource(R.string.reinstall_ssh_port_format, it),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
        }
        result.notificationEmail?.let {
            Text(
                text = stringResource(R.string.reinstall_notification_email_format, it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReinstallPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Reinstall(
            uiState =
                ReinstallUiState(
                    isLoading = false,
                    installed = "almalinux-10-x86_64",
                    templates = listOf("almalinux-10-x86_64", "debian-12", "ubuntu-24.04"),
                    selectedOs = "debian-12",
                ),
            onSelectOs = {},
            onReinstall = {},
            onBack = {},
        )
    }
}
