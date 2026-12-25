package pro.junjie.kiwipocket.ui.instances.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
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
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isEditMode) R.string.instance_edit_title else R.string.instance_add_title,
                        ),
                    )
                },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = uiState.nickname,
                onValueChange = onNicknameChange,
                label = { Text(stringResource(R.string.add_instance_nickname_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.veid,
                onValueChange = onVeidChange,
                label = { Text(stringResource(R.string.add_instance_veid_label)) },
                isError = uiState.veid.isNotBlank() && !uiState.isVeidNumeric,
                supportingText = {
                    if (uiState.veid.isNotBlank() && !uiState.isVeidNumeric) {
                        Text(stringResource(R.string.add_instance_veid_error))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = uiState.apiKey,
                onValueChange = onApiKeyChange,
                label = { Text(stringResource(R.string.add_instance_api_key_label)) },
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
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSave,
                enabled = uiState.canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddInstancePreview() {
    KiwiPocketTheme {
        AddInstance(
            uiState = AddInstanceUiState(nickname = "Tokyo VPS", veid = "1234567", apiKey = "secret"),
            onNicknameChange = {},
            onVeidChange = {},
            onApiKeyChange = {},
            onSave = {},
            onBack = {},
        )
    }
}