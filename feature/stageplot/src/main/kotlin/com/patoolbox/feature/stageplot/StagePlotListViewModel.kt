package com.patoolbox.feature.stageplot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patoolbox.core.data.StagePlotRepository
import com.patoolbox.core.model.StagePlot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StagePlotListUiState(
    val plots: List<StagePlot> = emptyList(),
)

@HiltViewModel
class StagePlotListViewModel @Inject constructor(
    private val repository: StagePlotRepository,
) : ViewModel() {

    val uiState: StateFlow<StagePlotListUiState> = repository.observeAll()
        .map { plots -> StagePlotListUiState(plots = plots) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StagePlotListUiState(),
        )

    fun create(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            onCreated(repository.create(name = name.ifBlank { DEFAULT_NAME }, jobId = null))
        }
    }

    fun delete(plot: StagePlot) {
        viewModelScope.launch { repository.delete(plot.id) }
    }

    private companion object {
        const val DEFAULT_NAME = "無題の配置図"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
