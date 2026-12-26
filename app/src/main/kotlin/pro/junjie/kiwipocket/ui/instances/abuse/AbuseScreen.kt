package pro.junjie.kiwipocket.ui.instances.abuse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.SuspensionRecord
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme
import pro.junjie.kiwipocket.ui.util.Formatting

@Composable
fun AbuseScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AbuseViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Abuse(
        uiState = uiState,
        onUnsuspend = viewModel::unsuspend,
        onResolveViolation = viewModel::resolvePolicyViolation,
        onConsumeLastAction = viewModel::consumeLastAction,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 滥用与暂停处理页：速率限制状态、暂停记录（可解除）、政策违规（可标记已处理）。
 *
 * unsuspend / resolvePolicyViolation 均为写操作，需二次确认。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Abuse(
    uiState: AbuseUiState,
    onUnsuspend: (Long) -> Unit,
    onResolveViolation: (Long) -> Unit,
    onConsumeLastAction: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 待确认的操作（null 表示无对话框）
    var pendingUnsuspendId by remember { mutableStateOf<Long?>(null) }
    var pendingResolveId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.abuse_title)) },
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
                uiState.isLoading &&
                    uiState.rateLimit == null &&
                    uiState.suspensionDetails == null &&
                    uiState.policyViolations.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null &&
                    uiState.rateLimit == null &&
                    uiState.suspensionDetails == null &&
                    uiState.policyViolations.isEmpty() -> {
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
                        RateLimitSection(uiState.rateLimit)

                        HorizontalDivider()

                        SuspensionSection(
                            details = uiState.suspensionDetails,
                            isActing = uiState.isActing,
                            onUnsuspendClick = { pendingUnsuspendId = it },
                        )

                        HorizontalDivider()

                        PolicyViolationsSection(
                            violations = uiState.policyViolations,
                            isActing = uiState.isActing,
                            onResolveClick = { pendingResolveId = it },
                        )

                        uiState.lastAction?.let { action ->
                            Text(
                                text = stringResource(
                                    if (action == AbuseAction.UNSUSPEND) {
                                        R.string.abuse_unsuspend_success
                                    } else {
                                        R.string.abuse_resolve_success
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
            }
        }
    }

    pendingUnsuspendId?.let { recordId ->
        AlertDialog(
            onDismissRequest = { pendingUnsuspendId = null },
            title = { Text(stringResource(R.string.abuse_confirm_unsuspend_title)) },
            text = { Text(stringResource(R.string.abuse_confirm_unsuspend_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUnsuspendId = null
                        onUnsuspend(recordId)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnsuspendId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingResolveId?.let { recordId ->
        AlertDialog(
            onDismissRequest = { pendingResolveId = null },
            title = { Text(stringResource(R.string.abuse_confirm_resolve_title)) },
            text = { Text(stringResource(R.string.abuse_confirm_resolve_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingResolveId = null
                        onResolveViolation(recordId)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingResolveId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** API 速率限制状态区。 */
@Composable
private fun RateLimitSection(
    rateLimit: RateLimitStatus?,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.abuse_rate_limit_title),
            style = MaterialTheme.typography.titleSmall,
        )
        SummaryRow(
            stringResource(R.string.abuse_rate_limit_15min),
            rateLimit?.remainingPoints15min?.toString() ?: "—",
        )
        SummaryRow(
            stringResource(R.string.abuse_rate_limit_24h),
            rateLimit?.remainingPoints24h?.toString() ?: "—",
        )
    }
}

/** 暂停记录区：年度汇总 + 记录列表（is_soft=1 可解除）。 */
@Composable
private fun SuspensionSection(
    details: SuspensionDetails?,
    isActing: Boolean,
    onUnsuspendClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.abuse_suspension_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (details == null) {
            Text(
                text = stringResource(R.string.abuse_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        SummaryRow(
            stringResource(R.string.abuse_suspension_count),
            details.suspensionCount?.toString() ?: "—",
        )
        SummaryRow(
            stringResource(R.string.abuse_points_usage),
            stringResource(
                R.string.abuse_points_usage_format,
                details.totalAbusePoints?.toString() ?: "—",
                details.maxAbusePoints?.toString() ?: "—",
            ),
        )
        if (details.suspensions.isEmpty()) {
            Text(
                text = stringResource(R.string.abuse_no_suspensions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        details.suspensions.forEach { record ->
            SuspensionRecordCard(
                record = record,
                evidence = record.evidenceRecordId?.let { details.evidence[it] },
                isActing = isActing,
                onUnsuspendClick = onUnsuspendClick,
            )
        }
    }
}

@Composable
private fun SuspensionRecordCard(
    record: SuspensionRecord,
    evidence: String?,
    isActing: Boolean,
    onUnsuspendClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    CardContainer(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = flagLabel(record.flag),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            record.abusePoints?.let {
                Text(
                    text = stringResource(R.string.abuse_points_format, it.toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        // is_soft=0 的记录无法通过 API 解除，仅提示联系客服
        if (record.isSoft) {
            Button(
                onClick = { onUnsuspendClick(record.recordId) },
                enabled = !isActing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.abuse_unsuspend))
            }
        } else {
            Text(
                text = stringResource(R.string.abuse_unsuspend_contact_support),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        evidence?.let { EvidenceToggle(it) }
    }
}

/** 政策违规区：待处理违规列表（is_soft=1 可标记已处理）。 */
@Composable
private fun PolicyViolationsSection(
    violations: List<PolicyViolation>,
    isActing: Boolean,
    onResolveClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.abuse_violations_title),
            style = MaterialTheme.typography.titleSmall,
        )
        if (violations.isEmpty()) {
            Text(
                text = stringResource(R.string.abuse_no_violations),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        violations.forEach { violation ->
            PolicyViolationCard(
                violation = violation,
                isActing = isActing,
                onResolveClick = onResolveClick,
            )
        }
    }
}

@Composable
private fun PolicyViolationCard(
    violation: PolicyViolation,
    isActing: Boolean,
    onResolveClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    CardContainer(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = flagLabel(violation.flag),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            violation.abusePoints?.let {
                Text(
                    text = stringResource(R.string.abuse_points_format, it.toString()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        violation.suspendAtEpochSeconds?.let {
            Text(
                text = stringResource(R.string.abuse_suspend_at_format, Formatting.formatDateTime(it)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        violation.timestampEpochSeconds?.let {
            Text(
                text = stringResource(R.string.abuse_created_at_format, Formatting.formatDateTime(it)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        violation.evidenceData?.let { EvidenceToggle(it) }
        if (violation.isSoft) {
            Button(
                onClick = { onResolveClick(violation.recordId) },
                enabled = !isActing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.abuse_resolve))
            }
        } else {
            Text(
                text = stringResource(R.string.abuse_resolve_contact_support),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 可展开的长文本（投诉 / 违规详情），默认折叠避免撑爆列表。 */
@Composable
private fun EvidenceToggle(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
        ) {
            Text(
                text = stringResource(
                    if (expanded) R.string.abuse_evidence_collapse else R.string.abuse_evidence_expand,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (expanded) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 记录卡片容器：垂直间距块。 */
@Composable
private fun CardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content()
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 将服务端滥用类型标志映射为本地化文案；未知类型直接展示原始值。 */
@Composable
private fun flagLabel(flag: String?): String =
    when (flag) {
        null -> stringResource(R.string.abuse_flag_unknown)
        "copyright" -> stringResource(R.string.abuse_flag_copyright)
        "spam" -> stringResource(R.string.abuse_flag_spam)
        "phishing" -> stringResource(R.string.abuse_flag_phishing)
        "malware" -> stringResource(R.string.abuse_flag_malware)
        "scanning" -> stringResource(R.string.abuse_flag_scanning)
        "ddos" -> stringResource(R.string.abuse_flag_ddos)
        else -> flag
    }

@Preview(showBackground = true)
@Composable
private fun AbusePreview() {
    KiwiPocketTheme {
        Abuse(
            uiState =
                AbuseUiState(
                    isLoading = false,
                    rateLimit = RateLimitStatus(remainingPoints15min = 90, remainingPoints24h = 850),
                    suspensionDetails =
                        SuspensionDetails(
                            suspensionCount = 1,
                            totalAbusePoints = 10,
                            maxAbusePoints = 50,
                            suspensions =
                                listOf(
                                    SuspensionRecord(
                                        recordId = 101,
                                        flag = "spam",
                                        isSoft = true,
                                        evidenceRecordId = 201,
                                        abusePoints = 10,
                                    ),
                                ),
                            evidence = mapOf(201L to "Spam complaint details from abuse team…"),
                        ),
                    policyViolations =
                        listOf(
                            PolicyViolation(
                                recordId = 301,
                                timestampEpochSeconds = 1_767_139_200L,
                                suspendAtEpochSeconds = 1_767_312_000L,
                                flag = "phishing",
                                isSoft = true,
                                abusePoints = 20,
                                evidenceData = "Phishing report details…",
                            ),
                        ),
                ),
            onUnsuspend = {},
            onResolveViolation = {},
            onConsumeLastAction = {},
            onBack = {},
        )
    }
}