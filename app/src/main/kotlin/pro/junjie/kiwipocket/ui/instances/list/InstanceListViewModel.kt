package pro.junjie.kiwipocket.ui.instances.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pro.junjie.kiwipocket.domain.model.VpsInstance
import pro.junjie.kiwipocket.domain.repository.InstanceRepository
import javax.inject.Inject

data class InstanceListUiState(
    val instances: List<VpsInstance> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class InstanceListViewModel @Inject constructor(
    instanceRepository: InstanceRepository,
) : ViewModel() {

    val uiState: StateFlow<InstanceListUiState> =
        instanceRepository.instances
            .map { InstanceListUiState(instances = it, isLoading = false) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = InstanceListUiState(),
            )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}