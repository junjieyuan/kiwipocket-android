package pro.junjie.kiwipocket.ui.instances.iso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun IsoScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IsoViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Iso(
        uiState = uiState,
        onMount = viewModel::mountIso,
        onUnmount = viewModel::unmountIso,
        onConsumeLastAction = viewModel::consumeLastAction,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * ISO 镜像页：挂载 / 卸载启动镜像。
 *
 * KiwiVM 未提供 ISO 列表接口，挂载目标为手动输入的镜像路径 / 名称；
 * 挂载后须完全关机再重启才会从镜像启动，卸载前同样建议二次确认。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Iso(
    uiState: IsoUiState,
    onMount: (String) -> Unit,
    onUnmount: () -> Unit,
    onConsumeLastAction: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isoPath by remember { mutableStateOf("") }
    var showUnmountDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.iso_title)) },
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
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.iso_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = isoPath,
                onValueChange = { isoPath = it },
                label = { Text(stringResource(R.string.iso_path_label)) },
                singleLine = true,
                enabled = !uiState.isActing,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onMount(isoPath) },
                enabled = !uiState.isActing && isoPath.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.iso_mount))
            }
            OutlinedButton(
                onClick = { showUnmountDialog = true },
                enabled = !uiState.isActing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.iso_unmount))
            }

            uiState.lastAction?.let { action ->
                Text(
                    text = stringResource(
                        if (action == IsoAction.MOUNT) {
                            R.string.iso_mount_submitted
                        } else {
                            R.string.iso_unmount_submitted
                        },
                    ),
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

    if (showUnmountDialog) {
        AlertDialog(
            onDismissRequest = { showUnmountDialog = false },
            title = { Text(stringResource(R.string.iso_confirm_unmount_title)) },
            text = { Text(stringResource(R.string.iso_confirm_unmount_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnmountDialog = false
                        onUnmount()
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showUnmountDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun IsoPreview() {
    KiwiPocketTheme {
        Iso(
            uiState = IsoUiState(),
            onMount = {},
            onUnmount = {},
            onConsumeLastAction = {},
            onBack = {},
        )
    }
}