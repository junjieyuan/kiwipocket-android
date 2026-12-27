package pro.junjie.kiwipocket.ui.instances.abuse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import pro.junjie.kiwipocket.domain.model.PolicyViolation
import pro.junjie.kiwipocket.domain.model.RateLimitStatus
import pro.junjie.kiwipocket.domain.model.SuspensionDetails
import pro.junjie.kiwipocket.domain.model.SuspensionRecord
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KeyValueRow
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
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
    var pendingUnsuspendId by remember { mutableStateOf<Long?>(null) }
    var pendingResolveId by remember { mutableStateOf<Long?>(null) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.abuse_title),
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

                        uiState.lastAction?.let { action ->
                            BannerCard(
                                message =
                                    stringResource(
                                        if (action == AbuseAction.UNSUSPEND) {
                                            R.string.abuse_unsuspend_success
                                        } else {
                                            R.string.abuse_resolve_success
                                        },
                                    ),
                                tone = BannerTone.SUCCESS,
                            )
                            LaunchedEffect(action) { onConsumeLastAction() }
                        }

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

                        RateLimitSection(uiState.rateLimit)

                        SuspensionSection(
                            details = uiState.suspensionDetails,
                            isActing = uiState.isActing,
                            onUnsuspendClick = { pendingUnsuspendId = it },
                        )

                        PolicyViolationsSection(
                            violations = uiState.policyViolations,
                            isActing = uiState.isActing,
                            onResolveClick = { pendingResolveId = it },
                        )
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
                Button(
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
                Button(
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

@Composable
private fun RateLimitSection(
    rateLimit: RateLimitStatus?,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.abuse_rate_limit_title),
        icon = KiwiIcons.Stats,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RateMetricTile(
                label = stringResource(R.string.abuse_rate_limit_15min),
                value = rateLimit?.remainingPoints15min?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
            RateMetricTile(
                label = stringResource(R.string.abuse_rate_limit_24h),
                value = rateLimit?.remainingPoints24h?.toString() ?: "—",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RateMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SuspensionSection(
    details: SuspensionDetails?,
    isActing: Boolean,
    onUnsuspendClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.abuse_suspension_title),
        icon = KiwiIcons.Shield,
        iconTint = MaterialTheme.colorScheme.secondary,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        if (details == null) {
            Text(
                text = stringResource(R.string.abuse_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
        }
        KeyValueRow(
            label = stringResource(R.string.abuse_suspension_count),
            value = details.suspensionCount?.toString() ?: "—",
        )
        KeyValueRow(
            label = stringResource(R.string.abuse_points_usage),
            value =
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = flagLabel(record.flag),
                    style = MaterialTheme.typography.titleSmall,
                )
                record.abusePoints?.let { points ->
                    PointsBadge(points)
                }
            }
            evidence?.let { EvidenceToggle(it) }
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
        }
    }
}

@Composable
private fun PolicyViolationsSection(
    violations: List<PolicyViolation>,
    isActing: Boolean,
    onResolveClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(R.string.abuse_violations_title),
        icon = KiwiIcons.Warning,
        iconTint =
            if (violations.isEmpty()) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            },
        iconContainerColor =
            if (violations.isEmpty()) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
    ) {
        if (violations.isEmpty()) {
            Text(
                text = stringResource(R.string.abuse_no_violations),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@SectionCard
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = flagLabel(violation.flag),
                    style = MaterialTheme.typography.titleSmall,
                )
                violation.abusePoints?.let { points ->
                    PointsBadge(points)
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
}

@Composable
private fun PointsBadge(points: Long) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = stringResource(R.string.abuse_points_format, points.toString()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun EvidenceToggle(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
        ) {
            Text(
                text =
                    stringResource(
                        if (expanded) R.string.abuse_evidence_collapse else R.string.abuse_evidence_expand,
                    ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (expanded) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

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

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AbusePreview() {
    KiwiPocketTheme(dynamicColor = false) {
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
