package com.amsolution.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amsolution.data.models.Algorithm
import com.amsolution.data.models.ExecutionLog
import com.amsolution.data.repository.AlgorithmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val algorithmRepository: AlgorithmRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeAlgorithms()
    }

    private fun observeAlgorithms() {
        viewModelScope.launch {
            algorithmRepository.observeAlgorithms()
                .collect { algorithms ->
                    _uiState.update { state ->
                        state.copy(
                            activeAlgorithms = algorithms.filter { it.isActive },
                            myAlgorithms = algorithms.filter { !it.isActive }
                        )
                    }
                }
        }
    }

    fun toggleAlgorithm(algorithmId: String, activate: Boolean) {
        viewModelScope.launch {
            if (activate) {
                algorithmRepository.activateAlgorithm(algorithmId)
            } else {
                algorithmRepository.deactivateAlgorithm(algorithmId)
            }
        }
    }
}

data class HomeUiState(
    val totalAssetValue: Double = 0.0,
    val dailyChangePercent: Double = 0.0,
    val activeAlgorithms: List<Algorithm> = emptyList(),
    val myAlgorithms: List<Algorithm> = emptyList(),
    val recentLogs: List<ExecutionLog> = emptyList()
)
