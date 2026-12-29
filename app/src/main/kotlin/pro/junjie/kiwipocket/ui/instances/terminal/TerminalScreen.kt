package pro.junjie.kiwipocket.ui.instances.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pro.junjie.kiwipocket.R
import pro.junjie.kiwipocket.ui.components.BannerCard
import pro.junjie.kiwipocket.ui.components.BannerTone
import pro.junjie.kiwipocket.ui.components.KiwiTopAppBar
import pro.junjie.kiwipocket.ui.theme.KiwiPocketTheme

/**
 * 终端页：基于 KiwiVM basicShell 的命令控制台。
 *
 * 单条命令同步执行（无会话 / 交互式 TTY），适合 ls / df / apt 等一次性命令；
 * `cd` 通过 basicShell/cd 切换目录并展示返回的 pwd。
 */
@Composable
fun TerminalScreen(
    instanceId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TerminalViewModel = hiltViewModel(),
) {
    LaunchedEffect(instanceId) { viewModel.bind(instanceId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Terminal(
        uiState = uiState,
        onSubmit = viewModel::submit,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Terminal(
    uiState: TerminalUiState,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var command by remember { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val listState = rememberLazyListState()

    // 新输出到达时自动滚动到底部。
    LaunchedEffect(uiState.lines.size) {
        if (uiState.lines.isNotEmpty()) {
            listState.animateScrollToItem(uiState.lines.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            KiwiTopAppBar(
                title = stringResource(R.string.terminal_title),
                subtitle = uiState.currentDir?.let { stringResource(R.string.terminal_current_dir_format, it) },
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            BannerCard(
                message = stringResource(R.string.terminal_hint),
                tone = BannerTone.INFO,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (uiState.isSending) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.lines, key = { it.id }) { line ->
                    TerminalLineItem(line = line)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text(stringResource(R.string.terminal_input_label)) },
                    placeholder = { Text(stringResource(R.string.terminal_input_placeholder)) },
                    singleLine = true,
                    enabled = !uiState.isSending,
                    shape = MaterialTheme.shapes.medium,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    keyboardOptions =
                        KeyboardOptions(
                            imeAction = ImeAction.Send,
                        ),
                    keyboardActions =
                        KeyboardActions(
                            onSend = {
                                if (!uiState.isSending && command.isNotBlank()) {
                                    onSubmit(command)
                                    command = ""
                                }
                            },
                        ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        onSubmit(command)
                        command = ""
                    },
                    enabled = !uiState.isSending && command.isNotBlank(),
                ) {
                    Text(stringResource(R.string.terminal_send))
                }
            }
        }
    }
}

/** 单条终端记录：命令行（$ 前缀）+ 输出 + 退出码。 */
@Composable
private fun TerminalLineItem(
    line: TerminalLine,
    modifier: Modifier = Modifier,
) {
    val outputColor =
        if (line.isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "$ ${line.command}",
            style = MaterialTheme.typography.labelLarge,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
        )
        val output = line.output
        if (line.usageHint) {
            Text(
                text = stringResource(R.string.terminal_cd_usage),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = outputColor,
            )
        } else if (!output.isNullOrBlank()) {
            // SelectionContainer：允许长按选择复制输出内容。
            SelectionContainer {
                Text(
                    text = output,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = outputColor,
                )
            }
        } else if (line.exitCode == null || line.exitCode == 0) {
            Text(
                text = stringResource(R.string.terminal_no_output),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (line.exitCode != null && line.exitCode != 0) {
            Text(
                text = stringResource(R.string.terminal_exit_code_format, line.exitCode),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TerminalPreview() {
    KiwiPocketTheme(dynamicColor = false) {
        Terminal(
            uiState =
                TerminalUiState(
                    currentDir = "/root",
                    lines =
                        listOf(
                            TerminalLine(
                                id = 0,
                                command = "df -h /",
                                output = "Filesystem  Size  Used Avail Use% Mounted on\n/dev/vda1   20G  4.2G   16G  21% /",
                                exitCode = 0,
                            ),
                            TerminalLine(
                                id = 1,
                                command = "ls /nonexistent",
                                output = "ls: cannot access '/nonexistent': No such file or directory",
                                exitCode = 2,
                                isError = true,
                            ),
                        ),
                ),
            onSubmit = {},
            onBack = {},
        )
    }
}