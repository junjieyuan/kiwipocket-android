package pro.junjie.kiwipocket.ui.instances.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.domain.model.NotificationPreference
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Notifications(
    uiState: NotificationsUiState,
    onToggle: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onConsumeSaveResult: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.notifications_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isSaving) {
                        Icon(
                            imageVector = KiwiIcons.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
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
                        if (uiState.saveSucceeded) {
                            BannerCard(
                                message = stringResource(R.string.notifications_save_success),
                                tone = BannerTone.SUCCESS,
                            )
                            LaunchedEffect(Unit) { onConsumeSaveResult() }
                        }

                        uiState.errorMessage?.let {
                            BannerCard(message = it, tone = BannerTone.ERROR)
                        }

                        SectionCard(
                            title = stringResource(R.string.notifications_title),
                            subtitle =
                                uiState.notificationEmail?.let {
                                    stringResource(R.string.notifications_email_format, it)
                                },
                            icon = KiwiIcons.Notifications,
                        ) {
                            if (uiState.preferences.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.notifications_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // 服务端按分类返回（Bandwidth Alerts / Security Notifications 等），
                            // groupBy 保持首次出现顺序；无分类（旧扁平形态）时不显示分组头。
                            uiState.preferences
                                .groupBy { it.category }
                                .forEach { (category, preferences) ->
                                    if (category != null) {
                                        Text(
                                            text = category,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 8.dp),
                                        )
                                    }
                                    preferences.forEach { preference ->
                                        PreferenceItemRow(
                                            preference = preference,
                                            enabled = !uiState.isSaving,
                                            onToggle = { onToggle(preference.preferenceId, it) },
                                        )
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceItemRow(
    preference: NotificationPreference,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .toggleable(
                    value = preference.enabled,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onToggle,
                ),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text =
                    preference.name
                        ?: stringResource(
                            R.string.notifications_preference_fallback,
                            preference.preferenceId.toString(),
                        ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = preference.enabled,
                onCheckedChange = null,
                enabled = enabled,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationsPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Notifications(
            uiState =
                NotificationsUiState(
                    isLoading = false,
                    notificationEmail = "demo@example.com",
                    preferences =
                        listOf(
                            NotificationPreference(
                                preferenceId = "kiwivm-os-reload-completed",
                                category = "System Notifications",
                                name = "OS 重装完成通知",
                                enabled = true,
                            ),
                            NotificationPreference(
                                preferenceId = "bandwidth-usage-alert-80",
                                category = "Bandwidth Alerts",
                                name = "Bandwidth usage alert at 80% threshold",
                                enabled = true,
                            ),
                            NotificationPreference(
                                preferenceId = "security-successful-login",
                                category = "Security Notifications",
                                name = "Successful login to KiwiVM",
                                enabled = false,
                            ),
                        ),
                ),
            onToggle = { _, _ -> },
            onRefresh = {},
            onConsumeSaveResult = {},
            onBack = {},
        )
    }
}
