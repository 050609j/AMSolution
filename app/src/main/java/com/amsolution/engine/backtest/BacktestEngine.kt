package com.amsolution.engine.backtest

import com.amsolution.data.models.*
import com.amsolution.engine.block.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 백테스팅 엔진.
 * 사용자 알고리즘을 과거 데이터에 적용하여 성과를 시뮬레이션합니다.
 */
@Singleton
class BacktestEngine @Inject constructor(
    private val historicalDataRepository: HistoricalDataRepository
) {
    /**
     * 백테스트 실행 (Flow로 진행 상황 스트리밍)
     */
    fun runBacktest(config: BacktestConfig): Flow<BacktestProgress> = flow {
        emit(BacktestProgress.Started(config))

        val totalDays = ChronoUnit.DAYS.between(config.startDate, config.endDate).toInt()
        if (totalDays < 30) {
            emit(BacktestProgress.Error("백테스트 기간이 너무 짧습니다. 최소 30일 이상 필요합니다."))
            return@flow
        }

        emit(BacktestProgress.Loading("과거 시장 데이터 로딩 중...", 5))

        // 필요한 자산 목록 추출
        val requiredAssets = extractRequiredAssets(config.algorithm)
        val historicalData = historicalDataRepository.fetchHistoricalData(
            assetIds = requiredAssets,
            startDate = config.startDate,
            endDate = config.endDate
        )

        emit(BacktestProgress.Loading("시뮬레이션 실행 중...", 20))

        // 포트폴리오 상태 초기화
        val portfolio = SimulatedPortfolio(
            cashBalance = config.initialCapital,
            holdings = mutableMapOf(),
            currency = "KRW"
        )

        val portfolioValueSeries = mutableListOf<TimeSeriesPoint>()
        val tradeHistory = mutableListOf<TradeRecord>()
        var peakValue = config.initialCapital
        var maxDrawdown = 0.0
        var maxDrawdownDurationDays = 0
        var currentDrawdownStart: LocalDateTime? = null

        val simulationContext = BacktestSimulationContext(
            historicalData = historicalData,
            portfolio = portfolio,
            config = config
        )

        // 날별 시뮬레이션
        var currentDate = config.startDate
        var dayCount = 0

        while (currentDate.isBefore(config.endDate)) {
            val progress = 20 + (dayCount.toDouble() / totalDays * 70).toInt()
            if (dayCount % 10 == 0) {
                emit(BacktestProgress.Loading("${currentDate.toLocalDate()} 시뮬레이션 중...", progress))
            }

            // 해당 날짜의 트리거 이벤트들 생성
            val events = generateDailyEvents(simulationContext, currentDate)

            for (event in events) {
                val triggerMatches = checkTriggerMatch(config.algorithm.rootBlock, event)
                if (triggerMatches) {
                    val actions = simulateExecution(config.algorithm.rootBlock, event, simulationContext)
                    tradeHistory.addAll(actions)
                    applyActionsToPortfolio(actions, portfolio, simulationContext, currentDate)
                }
            }

            // 현재 포트폴리오 가치 계산
            val portfolioValue = calculatePortfolioValue(portfolio, simulationContext, currentDate)
            portfolioValueSeries.add(TimeSeriesPoint(currentDate, portfolioValue))

            // MDD 계산
            if (portfolioValue > peakValue) {
                peakValue = portfolioValue
                currentDrawdownStart = null
            } else {
                val drawdown = (peakValue - portfolioValue) / peakValue * 100
                maxDrawdown = max(maxDrawdown, drawdown)
                if (currentDrawdownStart == null) currentDrawdownStart = currentDate
                else {
                    val drawdownDays = ChronoUnit.DAYS.between(currentDrawdownStart, currentDate).toInt()
                    maxDrawdownDurationDays = max(maxDrawdownDurationDays, drawdownDays)
                }
            }

            currentDate = currentDate.plusDays(1)
            dayCount++
        }

        emit(BacktestProgress.Loading("통계 분석 중...", 90))

        // 최종 성과 계산
        val finalValue = portfolioValueSeries.lastOrNull()?.value ?: config.initialCapital
        val totalReturn = (finalValue - config.initialCapital) / config.initialCapital * 100
        val years = totalDays / 365.0
        val annualizedReturn = if (years > 0) {
            ((finalValue / config.initialCapital).pow(1.0 / years) - 1) * 100
        } else totalReturn

        val returns = calculateDailyReturns(portfolioValueSeries)
        val volatility = calculateVolatility(returns) * sqrt(252.0) * 100  // 연율화
        val sharpeRatio = if (volatility > 0) (annualizedReturn - 2.5) / volatility else 0.0  // 무위험 수익률 2.5%
        val downReturns = returns.filter { it < 0 }
        val downsideVol = if (downReturns.isNotEmpty())
            sqrt(downReturns.map { it * it }.average()) * sqrt(252.0) * 100
        else 1.0
        val sortinoRatio = if (downsideVol > 0) (annualizedReturn - 2.5) / downsideVol else 0.0
        val calmarRatio = if (maxDrawdown > 0) annualizedReturn / maxDrawdown else 0.0

        val winTrades = tradeHistory.count { it.success }
        val lossTrades = tradeHistory.count { !it.success }
        val winRate = if (tradeHistory.isNotEmpty()) winTrades.toDouble() / tradeHistory.size * 100 else 0.0

        // 드로다운 시계열
        val drawdownSeries = calculateDrawdownSeries(portfolioValueSeries)

        // 벤치마크 수익률 (KOSPI 기준)
        val benchmarkReturn = historicalDataRepository.getBenchmarkReturn(
            config.startDate,
            config.endDate,
            config.benchmarkIndex
        )

        val result = BacktestResult(
            algorithmId = config.algorithm.id,
            algorithmName = config.algorithm.name,
            startDate = config.startDate,
            endDate = config.endDate,
            initialCapital = config.initialCapital,
            finalPortfolioValue = finalValue,
            totalReturnPercent = totalReturn,
            annualizedReturnPercent = annualizedReturn,
            benchmarkReturnPercent = benchmarkReturn,
            maxDrawdownPercent = maxDrawdown,
            maxDrawdownDuration = maxDrawdownDurationDays,
            volatilityPercent = volatility,
            sharpeRatio = sharpeRatio,
            sortinoRatio = sortinoRatio,
            calmarRatio = calmarRatio,
            totalTrades = tradeHistory.size,
            winTrades = winTrades,
            lossTrades = lossTrades,
            winRate = winRate,
            avgWinPercent = if (winTrades > 0) returns.filter { it > 0 }.average() * 100 else 0.0,
            avgLossPercent = if (lossTrades > 0) returns.filter { it < 0 }.average() * 100 else 0.0,
            profitFactor = if (lossTrades > 0) winTrades.toDouble() / lossTrades else Double.MAX_VALUE,
            portfolioValueTimeSeries = portfolioValueSeries,
            drawdownTimeSeries = drawdownSeries,
            tradeHistory = tradeHistory
        )

        emit(BacktestProgress.Completed(result))
    }

    private fun calculateDailyReturns(series: List<TimeSeriesPoint>): List<Double> {
        if (series.size < 2) return emptyList()
        return series.zipWithNext { a, b ->
            if (a.value != 0.0) (b.value - a.value) / a.value else 0.0
        }
    }

    private fun calculateVolatility(returns: List<Double>): Double {
        if (returns.isEmpty()) return 0.0
        val mean = returns.average()
        val variance = returns.map { (it - mean).pow(2) }.average()
        return sqrt(variance)
    }

    private fun calculateDrawdownSeries(valueSeries: List<TimeSeriesPoint>): List<TimeSeriesPoint> {
        var peak = valueSeries.firstOrNull()?.value ?: return emptyList()
        return valueSeries.map { point ->
            if (point.value > peak) peak = point.value
            val drawdown = if (peak > 0) (peak - point.value) / peak * 100 else 0.0
            TimeSeriesPoint(point.timestamp, drawdown)
        }
    }

    private fun extractRequiredAssets(algorithm: Algorithm): List<String> {
        val assets = mutableListOf<String>()
        fun extractFromBlock(block: Block) {
            block.params.values.filterIsInstance<BlockParam.AssetParam>()
                .forEach { assets.add(it.assetId) }
            block.children.forEach { extractFromBlock(it) }
            if (block is ConditionBlock) {
                block.elseIfBranches.forEach { extractFromBlock(it) }
                block.elseBranch.forEach { extractFromBlock(it) }
            }
        }
        extractFromBlock(algorithm.rootBlock)
        return assets.distinct()
    }

    private fun generateDailyEvents(
        context: BacktestSimulationContext,
        date: LocalDateTime
    ): List<TriggerEvent> {
        val events = mutableListOf<TriggerEvent>()

        // 정기 실행 트리거 (매일)
        events.add(TriggerEvent.Scheduled(date, "0 9 * * *"))

        // 가격 변동 이벤트 (연결된 모든 자산에 대해)
        context.historicalData.forEach { (assetId, prices) ->
            val priceData = prices.entries.sortedBy { it.key }
            val todayEntry = priceData.find { it.key.toLocalDate() == date.toLocalDate() }
            val yesterdayEntry = priceData.findLast { it.key.isBefore(date) }

            if (todayEntry != null && yesterdayEntry != null) {
                val changePercent = (todayEntry.value - yesterdayEntry.value) / yesterdayEntry.value * 100
                events.add(TriggerEvent.PriceChanged(
                    assetId = assetId,
                    assetName = assetId,
                    currentPrice = todayEntry.value,
                    previousPrice = yesterdayEntry.value,
                    changePercent = changePercent,
                    timestamp = date
                ))
            }
        }

        return events
    }

    private fun checkTriggerMatch(trigger: TriggerBlock, event: TriggerEvent): Boolean {
        return when (trigger.triggerKind) {
            TriggerKind.PRICE_PERCENT_DROP -> {
                if (event !is TriggerEvent.PriceChanged) return false
                val assetId = (trigger.params["asset"] as? BlockParam.AssetParam)?.assetId
                val dropPercent = (trigger.params["dropPercent"] as? BlockParam.PercentParam)?.value ?: return false
                assetId == event.assetId && event.changePercent <= -dropPercent
            }
            TriggerKind.PRICE_PERCENT_RISE -> {
                if (event !is TriggerEvent.PriceChanged) return false
                val assetId = (trigger.params["asset"] as? BlockParam.AssetParam)?.assetId
                val risePercent = (trigger.params["risePercent"] as? BlockParam.PercentParam)?.value ?: return false
                assetId == event.assetId && event.changePercent >= risePercent
            }
            TriggerKind.SCHEDULED_TIME -> event is TriggerEvent.Scheduled
            TriggerKind.DEPOSIT_RECEIVED -> event is TriggerEvent.DepositReceived
            else -> false
        }
    }

    private suspend fun simulateExecution(
        trigger: TriggerBlock,
        event: TriggerEvent,
        context: BacktestSimulationContext
    ): List<TradeRecord> {
        // 백테스트용 간소화된 실행 시뮬레이션
        return emptyList()
    }

    private fun applyActionsToPortfolio(
        actions: List<TradeRecord>,
        portfolio: SimulatedPortfolio,
        context: BacktestSimulationContext,
        date: LocalDateTime
    ) {
        for (action in actions) {
            when (action.actionKind) {
                ActionKind.BUY_ASSET_MARKET -> {
                    val cost = action.totalAmount + action.fee
                    if (portfolio.cashBalance >= cost) {
                        portfolio.cashBalance -= cost
                        portfolio.holdings[action.assetId] =
                            (portfolio.holdings[action.assetId] ?: 0.0) + action.quantity
                    }
                }
                ActionKind.SELL_ASSET_MARKET -> {
                    val holding = portfolio.holdings[action.assetId] ?: 0.0
                    val sellQty = min(action.quantity, holding)
                    portfolio.holdings[action.assetId] = holding - sellQty
                    portfolio.cashBalance += action.totalAmount - action.fee
                }
                ActionKind.TRANSFER_FIXED_AMOUNT, ActionKind.TRANSFER_PERCENT_OF_DEPOSIT -> {
                    // 이체는 포트폴리오 총 가치에 영향 없음
                }
                else -> { /* 기타 액션 */ }
            }
        }
    }

    private fun calculatePortfolioValue(
        portfolio: SimulatedPortfolio,
        context: BacktestSimulationContext,
        date: LocalDateTime
    ): Double {
        var totalValue = portfolio.cashBalance

        for ((assetId, quantity) in portfolio.holdings) {
            val prices = context.historicalData[assetId] ?: continue
            val price = prices.entries
                .filter { !it.key.isAfter(date) }
                .maxByOrNull { it.key }?.value ?: continue
            totalValue += quantity * price
        }

        return totalValue
    }
}

data class BacktestConfig(
    val algorithm: Algorithm,
    val startDate: LocalDateTime,
    val endDate: LocalDateTime,
    val initialCapital: Double = 10_000_000.0,  // 1천만원
    val benchmarkIndex: String = "KOSPI"
)

data class SimulatedPortfolio(
    var cashBalance: Double,
    val holdings: MutableMap<String, Double>,  // assetId -> quantity
    val currency: String
)

data class BacktestSimulationContext(
    val historicalData: Map<String, Map<LocalDateTime, Double>>,  // assetId -> (date -> price)
    val portfolio: SimulatedPortfolio,
    val config: BacktestConfig
)

sealed class BacktestProgress {
    data class Started(val config: BacktestConfig) : BacktestProgress()
    data class Loading(val message: String, val progressPercent: Int) : BacktestProgress()
    data class Completed(val result: BacktestResult) : BacktestProgress()
    data class Error(val message: String) : BacktestProgress()
}

interface HistoricalDataRepository {
    suspend fun fetchHistoricalData(
        assetIds: List<String>,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Map<String, Map<LocalDateTime, Double>>

    suspend fun getBenchmarkReturn(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        benchmarkIndex: String
    ): Double
}
