package pro.junjie.kiwipocket.ui.instances.network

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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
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

/**
 * 网络设置页：主机名、rDNS（PTR）、IPv6 子网、私有 IP。
 *
 * 释放 IPv6 子网与删除私有 IP 为破坏性操作，需二次确认。
 */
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
    // 每个 IPv4 的 PTR 输入框内容
    val ptrInputs = remember { mutableStateMapOf<String, String>() }
    var selectedPrivateIp by remember { mutableStateOf<String?>(null) }
    var availableExpanded by remember { mutableStateOf(false) }
    var pendingDeleteIpv6 by remember { mutableStateOf<String?>(null) }
    var pendingDeletePrivateIp by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.network_title)) },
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
                uiState.isLoading && uiState.hostname == null && uiState.ipv4Addresses.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.hostname == null && uiState.ipv4Addresses.isEmpty() -> {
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
                        HostnameSection(
                            currentHostname = uiState.hostname,
                            input = hostnameInput,
                            onInputChange = { hostnameInput = it },
                            isWorking = uiState.isWorking,
                            onSave = { onSetHostname(hostnameInput) },
                        )

                        HorizontalDivider()

                        PtrSection(
                            ipv4Addresses = uiState.ipv4Addresses,
                            ptrRecords = uiState.ptrRecords,
                            ptrInputs = ptrInputs,
                            onPtrInputChange = { ip, value -> ptrInputs[ip] = value },
                            isWorking = uiState.isWorking,
                            onSet = { ip -> onSetPtr(ip, ptrInputs[ip].orEmpty()) },
                        )

                        HorizontalDivider()

                        Ipv6Section(
                            subnets = uiState.ipv6Subnets,
                            maxCount = uiState.maxIpv6Count,
                            isWorking = uiState.isWorking,
                            onAddClick = onAddIpv6,
                            onDeleteClick = { pendingDeleteIpv6 = it },
                        )

                        HorizontalDivider()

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

                        uiState.lastAction?.let { action ->
                            Text(
                                text = stringResource(actionMessageRes(action)),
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
            }
        }
    }

    pendingDeleteIpv6?.let { subnet ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIpv6 = null },
            title = { Text(stringResource(R.string.network_confirm_delete_ipv6_title)) },
            text = { Text(stringResource(R.string.network_confirm_delete_ipv6_message, subnet)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteIpv6 = null
                        onDeleteIpv6(subnet)
                    },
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
                TextButton(
                    onClick = {
                        pendingDeletePrivateIp = null
                        onDeletePrivateIp(ip)
                    },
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

/** 主机名区：当前值 + 修改输入。 */
@Composable
private fun HostnameSection(
    currentHostname: String?,
    input: String,
    onInputChange: (String) -> Unit,
    isWorking: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.network_hostname_title),
            style = MaterialTheme.typography.titleSmall,
        )
        currentHostname?.let {
            Text(
                text = stringResource(R.string.network_current_hostname_format, it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text(stringResource(R.string.network_new_hostname_label)) },
            enabled = !isWorking,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onSave,
            enabled = input.isNotBlank() && !isWorking,
        ) {
            Text(stringResource(R.string.network_save_hostname))
        }
    }
}

/** rDNS（PTR）区：每个 IPv4 一行，显示当前 PTR 并可修改。 */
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.network_ptr_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (ipv4Addresses.isEmpty()) {
            Text(
                text = stringResource(R.string.network_no_ipv4),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        ipv4Addresses.forEach { ip ->
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val currentPtr = ptrRecords[ip]
                Text(
                    text = if (currentPtr.isNullOrBlank()) {
                        stringResource(R.string.network_ptr_row_format, ip, stringResource(R.string.network_ptr_unset))
                    } else {
                        stringResource(R.string.network_ptr_row_format, ip, currentPtr)
                    },
                    style = MaterialTheme.typography.bodySmall,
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
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSet(ip) },
                        enabled = ptrInputs[ip].isNullOrBlank().not() && !isWorking,
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

/** IPv6 区：子网列表（可释放）+ 分配新子网。 */
@Composable
private fun Ipv6Section(
    subnets: List<String>,
    maxCount: Long?,
    isWorking: Boolean,
    onAddClick: () -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.network_ipv6_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (maxCount != null) {
            Text(
                text = stringResource(R.string.network_ipv6_max_format, subnets.size, maxCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subnets.isEmpty()) {
            Text(
                text = stringResource(R.string.network_ipv6_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        subnets.forEach { subnet ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = subnet,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                TextButton(
                    onClick = { onDeleteClick(subnet) },
                    enabled = !isWorking,
                ) {
                    Text(
                        text = stringResource(R.string.network_delete_ipv6),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        Button(
            onClick = onAddClick,
            enabled = !isWorking,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.network_add_ipv6))
        }
        if (isWorking) {
            CircularProgressIndicator()
        }
    }
}

/** 私有 IP 区：已分配列表（可删除）+ 分配（指定或随机）。 */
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
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.network_private_ip_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (!supported) {
            // 套餐 / 机房不支持私有网络：不展示分配入口，改用本地化提示。
            Text(
                text = stringResource(R.string.network_private_ip_unsupported),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        if (assignedIps.isEmpty()) {
            Text(
                text = stringResource(R.string.network_private_ip_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        assignedIps.forEach { ip ->
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = ip,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                TextButton(
                    onClick = { onDeleteClick(ip) },
                    enabled = !isWorking,
                ) {
                    Text(
                        text = stringResource(R.string.network_delete_private_ip),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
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
                    modifier = Modifier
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
                OutlinedButton(
                    onClick = onAssignRandom,
                    enabled = !isWorking,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.network_assign_random))
                }
            }
        } else {
            // 无可分配列表时仍允许随机分配
            Button(
                onClick = onAssignRandom,
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.network_assign_random))
            }
        }
    }
}

/** 操作成功提示文案的资源映射。 */
private fun actionMessageRes(action: NetworkAction): Int =
    when (action) {
        NetworkAction.SET_HOSTNAME -> R.string.network_hostname_success
        NetworkAction.SET_PTR -> R.string.network_ptr_success
        NetworkAction.ADD_IPV6 -> R.string.network_add_ipv6_success
        NetworkAction.DELETE_IPV6 -> R.string.network_delete_ipv6_success
        NetworkAction.ASSIGN_PRIVATE_IP -> R.string.network_assign_private_ip_success
        NetworkAction.DELETE_PRIVATE_IP -> R.string.network_delete_private_ip_success
    }

@Preview(showBackground = true)
@Composable
private fun NetworkPreview() {
    KiwiPocketTheme {
        Network(
            uiState =
                NetworkUiState(
                    isLoading = false,
                    hostname = "demo-vps",
                    ipv4Addresses = listOf("198.51.100.100"),
                    ipv6Subnets = listOf("2001:db8::/64"),
                    privateIpAddresses = listOf("10.0.0.2"),
                    availablePrivateIps = listOf("10.0.0.3", "10.0.0.4"),
                    ptrRecords = mapOf("198.51.100.100" to "demo.example.com"),
                    maxIpv6Count = 1,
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