package pro.junjie.kiwipocket.ui.instances.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.components.SectionCard
import pro.junjie.kiwipocket.ui.icons.KiwiIcons
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

@Composable
fun AddInstanceScreen(
    onDone: () -> Unit,
    /** 非 null 时进入编辑模式（预填昵称 / VEID，不预填 API Key）。 */
    instanceId: Long? = null,
    modifier: Modifier = Modifier,
    viewModel: AddInstanceViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) {
        instanceId?.let(viewModel::bindForEdit)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AddInstance(
        uiState = uiState,
        onNicknameChange = viewModel::onNicknameChange,
        onVeidChange = viewModel::onVeidChange,
        onApiKeyChange = viewModel::onApiKeyChange,
        onSave = { viewModel.save(onDone) },
        onBack = onDone,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddInstance(
    uiState: AddInstanceUiState,
    onNicknameChange: (String) -> Unit,
    onVeidChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var apiKeyVisible by rememberSaveable { mutableStateOf(false) }
    val apiKeyState = rememberTextFieldState()
    LaunchedEffect(apiKeyState) {
        snapshotFlow { apiKeyState.text.toString() }.collect(onApiKeyChange)
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title =
                    stringResource(
                        if (uiState.isEditMode) R.string.instance_edit_title else R.string.instance_add_title,
                    ),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SectionCard(
                title = stringResource(R.string.add_instance_section_title),
                subtitle = stringResource(R.string.add_instance_section_subtitle),
                icon = KiwiIcons.Key,
            ) {
                OutlinedTextField(
                    value = uiState.nickname,
                    onValueChange = onNicknameChange,
                    label = { Text(stringResource(R.string.add_instance_nickname_label)) },
                    leadingIcon = {
                        Icon(imageVector = KiwiIcons.Server, contentDescription = null)
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = uiState.veid,
                    onValueChange = onVeidChange,
                    label = { Text(stringResource(R.string.add_instance_veid_label)) },
                    isError = uiState.veid.isNotBlank() && !uiState.isVeidNumeric,
                    supportingText =
                        if (uiState.veid.isNotBlank() && !uiState.isVeidNumeric) {
                            { Text(stringResource(R.string.add_instance_veid_error)) }
                        } else {
                            null
                        },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedSecureTextField(
                    state = apiKeyState,
                    label = { Text(stringResource(R.string.add_instance_api_key_label)) },
                    leadingIcon = {
                        Icon(imageVector = KiwiIcons.Key, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                            Icon(
                                imageVector =
                                    if (apiKeyVisible) KiwiIcons.VisibilityOff else KiwiIcons.Visibility,
                                contentDescription =
                                    stringResource(
                                        if (apiKeyVisible) {
                                            R.string.action_hide_password
                                        } else {
                                            R.string.action_show_password
                                        },
                                    ),
                            )
                        }
                    },
                    supportingText = {
                        Text(
                            stringResource(
                                if (uiState.isEditMode) {
                                    R.string.add_instance_api_key_keep_helper
                                } else {
                                    R.string.add_instance_api_key_helper
                                },
                            ),
                        )
                    },
                    shape = MaterialTheme.shapes.medium,
                    textObfuscationMode =
                        if (apiKeyVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = onSave,
                enabled = uiState.canSave,
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddInstancePreview() {
    KiwiPocketTheme(dynamicColor = false) {
        AddInstance(
            uiState = AddInstanceUiState(nickname = "Tokyo CN2 GIA", veid = "1234567", apiKey = "secret"),
            onNicknameChange = {},
            onVeidChange = {},
            onApiKeyChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
