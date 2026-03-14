package com.amsolution.ui.screens.backtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amsolution.data.models.Algorithm
import com.amsolution.data.models.BacktestResult
import com.amsolution.data.repository.AlgorithmRepository
import com.amsolution.engine.backtest.BacktestConfig
import com.amsolution.engine.backtest.BacktestEngine
import com.amsolution.engine.backtest.BacktestProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BacktestViewModel @Inject constructor(
    private val backtestEngine: BacktestEngine,
    private val algorithmRepository: AlgorithmRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BacktestUiState())
    val uiState: StateFlow<BacktestUiState> = _uiState.asStateFlow()

    fun loadAlgorithm(algorithmId: String) {
        viewModelScope.launch {
            val algorithm = algorithmRepository.getAlgorithmById(algorithmId)
            _uiState.update { it.copy(algorithm = algorithm) }
        }
    }

    fun runBacktest(config: BacktestConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true, errorMessage = null, result = null) }

            backtestEngine.runBacktest(config)
                .collect { progress ->
                    when (progress) {
                        is BacktestProgress.Started -> {
                            _uiState.update {
                                it.copy(progressMessage = "백테스트 시작", progressPercent = 0)
                            }
                        }
                        is BacktestProgress.Loading -> {
                            _uiState.update {
                                it.copy(
                                    progressMessage = progress.message,
                                    progressPercent = progress.progressPercent
                                )
                            }
                        }
                        is BacktestProgress.Completed -> {
                            _uiState.update {
                                it.copy(
                                    isRunning = false,
                                    progressPercent = 100,
                                    result = progress.result
                                )
                            }
                        }
                        is BacktestProgress.Error -> {
                            _uiState.update {
                                it.copy(isRunning = false, errorMessage = progress.message)
                            }
                        }
                    }
                }
        }
    }
}

data class BacktestUiState(
    val algorithm: Algorithm? = null,
    val isRunning: Boolean = false,
    val progressMessage: String = "",
    val progressPercent: Int = 0,
    val result: BacktestResult? = null,
    val errorMessage: String? = null
)
