package pro.junjie.kiwipocket.ui.instances.notifications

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun NotificationsScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Notifications(
        uiState = uiState,
        onToggle = viewModel::togglePreference,
        onRefresh = viewModel::refresh,
        onConsumeSaveResult = viewModel::consumeSaveResult,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * 通知设置页：接收邮箱 + 各项邮件通知开关。
 *
 * 开关切换即提交（乐观更新，失败回滚），提交期间禁用全部开关避免并发覆盖。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Notifications(
    uiState: NotificationsUiState,
    onToggle: (Int, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onConsumeSaveResult: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(onClick = onRefresh, enabled = !uiState.isSaving) {
                        Text(stringResource(R.string.action_refresh))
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
                uiState.isLoading && uiState.preferences.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                uiState.errorMessage != null && uiState.preferences.isEmpty() -> {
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
                        val email = uiState.notificationEmail
                        if (email != null) {
                            Text(
                                text = stringResource(R.string.notifications_email_format, email),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        HorizontalDivider()

                        if (uiState.preferences.isEmpty()) {
                            Text(
                                text = stringResource(R.string.notifications_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        uiState.preferences.forEach { preference ->
                            PreferenceRow(
                                preference = preference,
                                enabled = !uiState.isSaving,
                                onToggle = { onToggle(preference.preferenceId, it) },
                            )
                        }

                        if (uiState.saveSucceeded) {
                            Text(
                                text = stringResource(R.string.notifications_save_success),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LaunchedEffect(Unit) { onConsumeSaveResult() }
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
}

/** 单条偏好行：名称 + 开关。名称缺失时回退为「通知 #ID」。 */
@Composable
private fun PreferenceRow(
    preference: NotificationPreference,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = preference.name ?: stringResource(R.string.notifications_preference_fallback, preference.preferenceId.toString()),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = preference.enabled,
            onCheckedChange = onToggle,
            enabled = enabled,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationsPreview() {
    KiwiPocketTheme {
        Notifications(
            uiState =
                NotificationsUiState(
                    isLoading = false,
                    notificationEmail = "demo@example.com",
                    preferences =
                        listOf(
                            NotificationPreference(preferenceId = 0, name = "OS 重装完成通知", enabled = true),
                            NotificationPreference(preferenceId = 1, name = "快照创建完成通知", enabled = true),
                            NotificationPreference(preferenceId = 2, name = "账户安全通知", enabled = false),
                        ),
                ),
            onToggle = { _, _ -> },
            onRefresh = {},
            onConsumeSaveResult = {},
            onBack = {},
        )
    }
}