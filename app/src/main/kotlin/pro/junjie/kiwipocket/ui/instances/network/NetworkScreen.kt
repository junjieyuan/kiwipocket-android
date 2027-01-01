package pro.junjie.kiwipocket.ui.instances.network

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun NetworkScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NetworkViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Network(
        uiState = uiState,
        onSetHostname = viewModel::setHostname,
        onSetPtr = viewModel::setPtr,
        onAddIpv6 = viewModel::addIpv6,
        onDeleteIpv6 = viewModel::deleteIpv6,
        onAssignPrivateIp = viewModel::assignPrivateIp,
        onDeletePrivateIp = viewModel::deletePrivateIp,
        onConsumeLastAction = viewModel::consumeLastAction,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Network(
    uiState: NetworkUiState,
    onSetHostname: (String) -> Unit,
    onSetPtr: (String, String) -> Unit,
    onAddIpv6: () -> Unit,
    onDeleteIpv6: (String) -> Unit,
    onAssignPrivateIp: (String?) -> Unit,
    onDeletePrivateIp: (String) -> Unit,
    onConsumeLastAction: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hostnameInput by remember { mutableStateOf("") }
    val ptrInputs = remember { mutableStateMapOf<String, String>() }
    var selectedPrivateIp by remember { mutableStateOf<String?>(null) }
    var availableExpanded by remember { mutableStateOf(false) }
    var pendingDeleteIpv6 by remember { mutableStateOf<String?>(null) }
    var pendingDeletePrivateIp by remember { mutableStateOf<String?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.network_title),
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
                uiState.isLoading && uiState.hostname == null && uiState.ipv4Addresses.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.hostname == null && uiState.ipv4Addresses.isEmpty() -> {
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
                        if (uiState.isWorking) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                            )
                        }

                        uiState.lastAction?.let { action ->
                            BannerCard(
                                message = stringResource(actionMessageRes(action)),
                                tone = BannerTone.SUCCESS,
                            )
                            LaunchedEffect(action) { onConsumeLastAction() }
                        }

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

                        HostnameSection(
                            currentHostname = uiState.hostname,
                            input = hostnameInput,
                            onInputChange = { hostnameInput = it },
                            isWorking = uiState.isWorking,
                            onSave = { onSetHostname(hostnameInput) },
                        )

                        PtrSection(
                            ipv4Addresses = uiState.ipv4Addresses,
                            ptrRecords = uiState.ptrRecords,
                            ptrInputs = ptrInputs,
                            onPtrInputChange = { ip, value -> ptrInputs[ip] = value },
                            isWorking = uiState.isWorking,
                            onSet = { ip -> onSetPtr(ip, ptrInputs[ip].orEmpty()) },
                        )

                        Ipv6Section(
                            subnets = uiState.ipv6Subnets,
                            maxCount = uiState.maxIpv6Count,
                            isWorking = uiState.isWorking,
                            onAddClick = onAddIpv6,
                            onDeleteClick = { pendingDeleteIpv6 = it },
                        )

                        PrivateIpSection(
                            supported = uiState.privateNetworkSupported,
                            assignedIps = uiState.privateIpAddresses,
                            availableIps = uiState.availablePrivateIps,
                            selectedIp = selectedPrivateIp,
                            onSelectIp = {
                                selectedPrivateIp = it
                                availableExpanded = false
                            },
                            availableExpanded = availableExpanded,
                            onAvailableExpandedChange = { availableExpanded = it },
                            isWorking = uiState.isWorking,
                            onAssignSelected = { onAssignPrivateIp(selectedPrivateIp) },
                            onAssignRandom = { onAssignPrivateIp(null) },
                            onDeleteClick = { pendingDeletePrivateIp = it },
                        )
                    }
                }
            }
        }
    }

    pendingDeleteIpv6?.let { subnet ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIpv6 = null },
            title = { Text(stringResource(R.string.network_confirm_delete_ipv6_title)) },
            text = { Text(stringResource(R.string.network_confirm_delete_ipv6_message, subnet)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteIpv6 = null
                        onDeleteIpv6(subnet)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteIpv6 = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingDeletePrivateIp?.let { ip ->
        AlertDialog(
            onDismissRequest = { pendingDeletePrivateIp = null },
            title = { Text(stringResource(R.string.network_confirm_delete_private_ip_title)) },
            text = { Text(stringResource(R.string.network_confirm_delete_private_ip_message, ip)) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePrivateIp = null
                        onDeletePrivateIp(ip)
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePrivateIp = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun HostnameSection(
    currentHostname: String?,
    input: String,
    onInputChange: (String) -> Unit,
    isWorking: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.network_hostname_title),
        subtitle =
            currentHostname?.let {
                stringResource(R.string.network_current_hostname_format, it)
            },
        icon = KiwiIcons.Server,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text(stringResource(R.string.network_new_hostname_label)) },
                enabled = !isWorking,
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onSave,
                enabled = input.isNotBlank() && !isWorking,
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Composable
private fun PtrSection(
    ipv4Addresses: List<String>,
    ptrRecords: Map<String, String>,
    ptrInputs: Map<String, String>,
    onPtrInputChange: (String, String) -> Unit,
    isWorking: Boolean,
    onSet: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.network_ptr_title),
        icon = KiwiIcons.Network,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        if (ipv4Addresses.isEmpty()) {
            Text(
                text = stringResource(R.string.network_no_ipv4),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }
        ipv4Addresses.forEach { ip ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val currentPtr = ptrRecords[ip]
                    Text(
                        text =
                            if (currentPtr.isNullOrBlank()) {
                                stringResource(
                                    R.string.network_ptr_row_format,
                                    ip,
                                    stringResource(R.string.network_ptr_unset),
                                )
                            } else {
                                stringResource(R.string.network_ptr_row_format, ip, currentPtr)
                            },
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = ptrInputs[ip].orEmpty(),
                            onValueChange = { onPtrInputChange(ip, it) },
                            label = { Text(stringResource(R.string.network_ptr_input_label)) },
                            enabled = !isWorking,
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { onSet(ip) },
                            enabled = !ptrInputs[ip].isNullOrBlank() && !isWorking,
                        ) {
                            Text(stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Ipv6Section(
    subnets: List<String>,
    maxCount: Long?,
    isWorking: Boolean,
    onAddClick: () -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.network_ipv6_title),
        icon = KiwiIcons.Network,
        trailingHeader =
            maxCount?.let { limit ->
                {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stringResource(R.string.network_ipv6_max_format, subnets.size, limit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            },
    ) {
        if (subnets.isEmpty()) {
            Text(
                text = stringResource(R.string.network_ipv6_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        subnets.forEach { subnet ->
            AddressItemRow(
                address = subnet,
                deleteLabel = stringResource(R.string.network_delete_ipv6),
                enabled = !isWorking,
                onDelete = { onDeleteClick(subnet) },
            )
        }
        FilledTonalButton(
            onClick = onAddClick,
            enabled = !isWorking,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.network_add_ipv6))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivateIpSection(
    supported: Boolean = true,
    assignedIps: List<String>,
    availableIps: List<String>,
    selectedIp: String?,
    onSelectIp: (String) -> Unit,
    availableExpanded: Boolean,
    onAvailableExpandedChange: (Boolean) -> Unit,
    isWorking: Boolean,
    onAssignSelected: () -> Unit,
    onAssignRandom: () -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.network_private_ip_title),
        icon = KiwiIcons.Network,
        iconTint = MaterialTheme.colorScheme.tertiary,
        iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        if (!supported) {
            BannerCard(
                message = stringResource(R.string.network_private_ip_unsupported),
                tone = BannerTone.INFO,
            )
            return@SectionCard
        }
        if (assignedIps.isEmpty()) {
            Text(
                text = stringResource(R.string.network_private_ip_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        assignedIps.forEach { ip ->
            AddressItemRow(
                address = ip,
                deleteLabel = stringResource(R.string.network_delete_private_ip),
                enabled = !isWorking,
                onDelete = { onDeleteClick(ip) },
            )
        }
        if (availableIps.isNotEmpty()) {
            ExposedDropdownMenuBox(
                expanded = availableExpanded,
                onExpandedChange = onAvailableExpandedChange,
            ) {
                OutlinedTextField(
                    value = selectedIp.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.network_private_ip_select_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = availableExpanded) },
                    enabled = !isWorking,
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = availableExpanded,
                    onDismissRequest = { onAvailableExpandedChange(false) },
                ) {
                    availableIps.forEach { ip ->
                        DropdownMenuItem(
                            text = { Text(ip, fontFamily = FontFamily.Monospace) },
                            onClick = { onSelectIp(ip) },
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onAssignSelected,
                    enabled = selectedIp != null && !isWorking,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.network_assign_selected))
                }
                FilledTonalButton(
                    onClick = onAssignRandom,
                    enabled = !isWorking,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.network_assign_random))
                }
            }
        } else {
            FilledTonalButton(
                onClick = onAssignRandom,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.network_assign_random))
            }
        }
    }
}

@Composable
private fun AddressItemRow(
    address: String,
    deleteLabel: String,
    enabled: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = address,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText("KiwiPocket", address)),
                        )
                    }
                },
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = KiwiIcons.Copy,
                    contentDescription = stringResource(R.string.action_copy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            TextButton(
                onClick = onDelete,
                enabled = enabled,
            ) {
                Text(
                    text = deleteLabel,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun actionMessageRes(action: NetworkAction): Int =
    when (action) {
        NetworkAction.SET_HOSTNAME -> R.string.network_hostname_success
        NetworkAction.SET_PTR -> R.string.network_ptr_success
        NetworkAction.ADD_IPV6 -> R.string.network_add_ipv6_success
        NetworkAction.DELETE_IPV6 -> R.string.network_delete_ipv6_success
        NetworkAction.ASSIGN_PRIVATE_IP -> R.string.network_assign_private_ip_success
        NetworkAction.DELETE_PRIVATE_IP -> R.string.network_delete_private_ip_success
    }

@Preview(showBackground = true, heightDp = 960)
@Composable
private fun NetworkPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Network(
            uiState =
                NetworkUiState(
                    isLoading = false,
                    hostname = "tokyo-node-01",
                    ipv4Addresses = listOf("198.51.100.100"),
                    ipv6Subnets = listOf("2001:db8:abcd:0012::/64"),
                    privateIpAddresses = listOf("10.0.0.2"),
                    availablePrivateIps = listOf("10.0.0.3", "10.0.0.4"),
                    ptrRecords = mapOf("198.51.100.100" to "node01.example.com"),
                    maxIpv6Count = 2,
                ),
            onSetHostname = {},
            onSetPtr = { _, _ -> },
            onAddIpv6 = {},
            onDeleteIpv6 = {},
            onAssignPrivateIp = {},
            onDeletePrivateIp = {},
            onConsumeLastAction = {},
            onBack = {},
        )
    }
}
