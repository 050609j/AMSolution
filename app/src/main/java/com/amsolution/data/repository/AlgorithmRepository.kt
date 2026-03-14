package com.amsolution.data.repository

import com.amsolution.data.models.Algorithm
import com.amsolution.data.models.BacktestResult
import com.amsolution.data.models.ExecutionLog
import kotlinx.coroutines.flow.Flow

interface AlgorithmRepository {
    suspend fun getAlgorithmById(id: String): Algorithm?
    suspend fun getAllAlgorithms(): List<Algorithm>
    fun observeAlgorithms(): Flow<List<Algorithm>>
    suspend fun saveAlgorithm(algorithm: Algorithm): String  // returns saved id
    suspend fun deleteAlgorithm(id: String)
    suspend fun activateAlgorithm(id: String)
    suspend fun deactivateAlgorithm(id: String)
    suspend fun saveBacktestResult(result: BacktestResult)
    suspend fun getBacktestResults(algorithmId: String): List<BacktestResult>
    suspend fun getExecutionLogs(algorithmId: String, limit: Int = 50): List<ExecutionLog>
}
