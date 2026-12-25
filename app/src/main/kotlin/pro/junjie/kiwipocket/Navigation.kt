package pro.junjie.kiwipocket

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import pro.junjie.kiwipocket.ui.instances.add.AddInstanceScreen
import pro.junjie.kiwipocket.ui.instances.detail.InstanceDetailScreen
import pro.junjie.kiwipocket.ui.instances.list.InstanceListScreen
import pro.junjie.kiwipocket.ui.instances.reinstall.ReinstallScreen

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(InstanceList)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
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
            },
    )
}