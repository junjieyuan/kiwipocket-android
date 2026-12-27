package pro.junjie.kiwipocket.ui.instances.iso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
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
    var showMountDialog by remember { mutableStateOf(false) }
    var showUnmountDialog by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.iso_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (uiState.isActing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
            }

            BannerCard(
                message = stringResource(R.string.iso_hint),
                tone = BannerTone.INFO,
            )

            uiState.lastAction?.let { action ->
                BannerCard(
                    message =
                        stringResource(
                            if (action == IsoAction.MOUNT) {
                                R.string.iso_mount_submitted
                            } else {
                                R.string.iso_unmount_submitted
                            },
                        ),
                    tone = BannerTone.SUCCESS,
                )
                LaunchedEffect(action) { onConsumeLastAction() }
            }

            uiState.errorMessage?.let {
                BannerCard(message = it, tone = BannerTone.ERROR)
            }

            SectionCard(
                title = stringResource(R.string.iso_title),
                icon = KiwiIcons.Iso,
            ) {
                OutlinedTextField(
                    value = isoPath,
                    onValueChange = { isoPath = it },
                    label = { Text(stringResource(R.string.iso_path_label)) },
                    singleLine = true,
                    enabled = !uiState.isActing,
                    shape = MaterialTheme.shapes.medium,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { showMountDialog = true },
                        enabled = !uiState.isActing && isoPath.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.iso_mount))
                    }
                    OutlinedButton(
                        onClick = { showUnmountDialog = true },
                        enabled = !uiState.isActing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.iso_unmount))
                    }
                }
            }
        }
    }

    if (showMountDialog) {
        AlertDialog(
            onDismissRequest = { showMountDialog = false },
            title = { Text(stringResource(R.string.iso_confirm_mount_title)) },
            text = {
                Text(stringResource(R.string.iso_confirm_mount_message, isoPath.trim()))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMountDialog = false
                        onMount(isoPath)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showMountDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showUnmountDialog) {
        AlertDialog(
            onDismissRequest = { showUnmountDialog = false },
            title = { Text(stringResource(R.string.iso_confirm_unmount_title)) },
            text = { Text(stringResource(R.string.iso_confirm_unmount_message)) },
            confirmButton = {
                Button(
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
    KiwiPocketTheme(dynamicColor = false) {
        Iso(
            uiState = IsoUiState(),
            onMount = {},
            onUnmount = {},
            onConsumeLastAction = {},
            onBack = {},
        )
    }
}
