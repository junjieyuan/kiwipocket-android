package pro.junjie.kiwipocket

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import pro.junjie.kiwipocket.ui.instances.abuse.AbuseScreen
import pro.junjie.kiwipocket.ui.instances.add.AddInstanceScreen
import pro.junjie.kiwipocket.ui.instances.credentials.CredentialsScreen
import pro.junjie.kiwipocket.ui.instances.detail.InstanceDetailScreen
import pro.junjie.kiwipocket.ui.instances.iso.IsoScreen
import pro.junjie.kiwipocket.ui.instances.list.InstanceListScreen
import pro.junjie.kiwipocket.ui.instances.migration.MigrationScreen
import pro.junjie.kiwipocket.ui.instances.notifications.NotificationsScreen
import pro.junjie.kiwipocket.ui.instances.network.NetworkScreen
import pro.junjie.kiwipocket.ui.instances.reinstall.ReinstallScreen
import pro.junjie.kiwipocket.ui.instances.snapshots.SnapshotsScreen
import pro.junjie.kiwipocket.ui.instances.stats.StatsScreen
import pro.junjie.kiwipocket.ui.instances.terminal.TerminalScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(InstanceList)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators =
            listOf(
                // 场景与保存状态恢复的默认装饰器
                rememberSaveableStateHolderNavEntryDecorator(),
                // 为每个 NavEntry 提供独立的 ViewModelStore，
                // 避免 hiltViewModel() 回退到 Activity 级共享实例（曾导致添加页残留编辑状态）
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<InstanceList> {
                    InstanceListScreen(
                        onInstanceClick = { id -> backStack.add(InstanceDetail(id)) },
                        onAddClick = { backStack.add(AddInstance) },
                    )
                }
                entry<InstanceDetail> { key ->
                    InstanceDetailScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                        onEditClick = { backStack.add(EditInstance(key.instanceId)) },
                        onDeleted = { backStack.removeLastOrNull() },
                        onReinstallClick = { backStack.add(ReinstallInstance(key.instanceId)) },
                        onCredentialsClick = { backStack.add(Credentials(key.instanceId)) },
                        onStatsClick = { backStack.add(Stats(key.instanceId)) },
                        onAbuseClick = { backStack.add(Abuse(key.instanceId)) },
                        onNetworkClick = { backStack.add(Network(key.instanceId)) },
                        onSnapshotsClick = { backStack.add(Snapshots(key.instanceId)) },
                        onNotificationsClick = { backStack.add(Notifications(key.instanceId)) },
                        onMigrationClick = { backStack.add(Migration(key.instanceId)) },
                        onIsoClick = { backStack.add(Iso(key.instanceId)) },
                        onTerminalClick = { backStack.add(Terminal(key.instanceId)) },
                    )
                }
                entry<AddInstance> {
                    AddInstanceScreen(onDone = { backStack.removeLastOrNull() })
                }
                entry<EditInstance> { key ->
                    AddInstanceScreen(
                        instanceId = key.instanceId,
                        onDone = { backStack.removeLastOrNull() },
                    )
                }
                entry<ReinstallInstance> { key ->
                    ReinstallScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Credentials> { key ->
                    CredentialsScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Stats> { key ->
                    StatsScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Abuse> { key ->
                    AbuseScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Network> { key ->
                    NetworkScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Snapshots> { key ->
                    SnapshotsScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Notifications> { key ->
                    NotificationsScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Migration> { key ->
                    MigrationScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Iso> { key ->
                    IsoScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Terminal> { key ->
                    TerminalScreen(
                        instanceId = key.instanceId,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
            },
    )
}