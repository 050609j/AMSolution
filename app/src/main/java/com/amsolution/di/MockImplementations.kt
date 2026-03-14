package com.amsolution.di

import com.amsolution.data.models.*
import com.amsolution.data.repository.AlgorithmRepository
import com.amsolution.data.repository.MarketRepository
import com.amsolution.engine.backtest.HistoricalDataRepository
import com.amsolution.engine.block.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDateTime
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

/**
 * 개발/테스트용 Mock 구현체들.
 * 실제 서비스에서는 각각 실제 API 연동 구현체로 교체합니다.
 *
 * 실제 구현 예정:
 * - FinanceDataProvider -> Yahoo Finance API / KIS Developers API
 * - AccountDataProvider -> 오픈뱅킹 API / 증권사 OpenAPI
 * - ActionExecutor -> 실제 거래 API 연동
 * - AlgorithmRepository -> Room DB 구현체
 * - MarketRepository -> Firebase Firestore / 자체 백엔드
 * - HistoricalDataRepository -> Alpha Vantage / DART API
 */

class MockFinanceDataProvider : FinanceDataProvider {
    private val basePrice = mapOf(
        "AAPL" to 180.0,
        "TSLA" to 250.0,
        "005930" to 70000.0,  // 삼성전자
        "000660" to 130000.0  // SK하이닉스
    )

    override suspend fun getCurrentPrice(assetId: String): Double {
        val base = basePrice[assetId] ?: 100.0
        return base * (1 + Random.nextDouble(-0.02, 0.02))
    }

    override suspend fun getHistoricalPrices(assetId: String, days: Int): List<Double> {
        val base = basePrice[assetId] ?: 100.0
        return buildList {
            var price = base * 0.8
            repeat(days) {
                price *= (1 + Random.nextDouble(-0.02, 0.025))
                add(price)
            }
        }
    }

    override suspend fun getMovingAverage(assetId: String, period: Int): Double {
        val prices = getHistoricalPrices(assetId, period)
        return prices.average()
    }

    override suspend fun isMarketOpen(): Boolean {
        val hour = LocalDateTime.now().hour
        return hour in 9..15
    }

    override suspend fun getExchangeRate(fromCurrency: String, toCurrency: String): Double {
        return when {
            fromCurrency == "KRW" && toCurrency == "USD" -> 1.0 / 1350.0
            fromCurrency == "USD" && toCurrency == "KRW" -> 1350.0
            else -> 1.0
        }
    }

    override suspend fun getAssetInfo(assetId: String): AssetInfo? {
        val price = getCurrentPrice(assetId)
        return AssetInfo(
            id = assetId,
            name = assetId,
            ticker = assetId,
            exchange = "NASDAQ",
            currency = "USD",
            currentPrice = price,
            dayChangePercent = Random.nextDouble(-3.0, 3.0)
        )
    }
}

class MockAccountDataProvider : AccountDataProvider {
    private val balances = mutableMapOf(
        "account_bank_a" to 10_000_000.0,
        "account_stock_b" to 5_000_000.0
    )
    private val holdings = mutableMapOf(
        "AAPL" to 10.0,
        "TSLA" to 5.0
    )

    override suspend fun getBalance(accountId: String): Double =
        balances[accountId] ?: 0.0

    override suspend fun getCurrencyBalance(accountId: String, currency: String): Double {
        return if (currency == "USD") 2000.0 else getBalance(accountId)
    }

    override suspend fun getHoldingQuantity(assetId: String): Double =
        holdings[assetId] ?: 0.0

    override suspend fun getAccountInfo(accountId: String): AccountInfo? =
        AccountInfo(
            id = accountId,
            name = "테스트 계좌",
            institution = "테스트 은행",
            totalBalance = getBalance(accountId),
            currency = "KRW"
        )

    override suspend fun getAllAccounts(): List<AccountInfo> =
        balances.map { (id, balance) ->
            AccountInfo(id = id, name = id, institution = "테스트", totalBalance = balance, currency = "KRW")
        }
}

class MockActionExecutor : ActionExecutor {
    override suspend fun execute(action: ResolvedAction, context: ExecutionContext): ActionResult {
        return ActionResult(action = action, success = true, resultMessage = "Mock 실행 완료")
    }
}

class MockAlgorithmRepository : AlgorithmRepository {
    private val algorithms = mutableMapOf<String, Algorithm>()
    private val algorithmFlow = MutableStateFlow<List<Algorithm>>(emptyList())

    override suspend fun getAlgorithmById(id: String): Algorithm? = algorithms[id]

    override suspend fun getAllAlgorithms(): List<Algorithm> = algorithms.values.toList()

    override fun observeAlgorithms(): Flow<List<Algorithm>> = algorithmFlow

    override suspend fun saveAlgorithm(algorithm: Algorithm): String {
        val id = algorithm.id.ifEmpty { UUID.randomUUID().toString() }
        val saved = algorithm.copy(id = id, updatedAt = LocalDateTime.now())
        algorithms[id] = saved
        algorithmFlow.value = algorithms.values.toList()
        return id
    }

    override suspend fun deleteAlgorithm(id: String) {
        algorithms.remove(id)
        algorithmFlow.value = algorithms.values.toList()
    }

    override suspend fun activateAlgorithm(id: String) {
        algorithms[id]?.let { algo ->
            algorithms[id] = algo.copy(isActive = true)
            algorithmFlow.value = algorithms.values.toList()
        }
    }

    override suspend fun deactivateAlgorithm(id: String) {
        algorithms[id]?.let { algo ->
            algorithms[id] = algo.copy(isActive = false)
            algorithmFlow.value = algorithms.values.toList()
        }
    }

    override suspend fun saveBacktestResult(result: BacktestResult) { /* mock */ }

    override suspend fun getBacktestResults(algorithmId: String): List<BacktestResult> = emptyList()

    override suspend fun getExecutionLogs(algorithmId: String, limit: Int): List<ExecutionLog> = emptyList()
}

class MockMarketRepository : MarketRepository {
    override suspend fun getPosts(category: String, sortByPeriod: BacktestPeriod): List<MarketPost> {
        return generateSamplePosts()
    }

    override suspend fun getFeaturedTemplates(): List<MarketPost> {
        return generateSampleTemplates()
    }

    override suspend fun searchPosts(query: String): List<MarketPost> {
        return generateSamplePosts().filter {
            it.title.contains(query, ignoreCase = true) ||
            it.detailDescription.contains(query, ignoreCase = true)
        }
    }

    override suspend fun getPostById(postId: String): MarketPost? = null

    override suspend fun publishAlgorithm(
        algorithm: Algorithm, title: String, description: String, tags: List<String>
    ): String = UUID.randomUUID().toString()

    override suspend fun likePost(postId: String) { /* mock */ }

    override suspend fun downloadAlgorithm(postId: String): Algorithm? = null

    private fun generateSamplePosts(): List<MarketPost> {
        // 샘플 Trigger 블록 생성
        val sampleTrigger = TriggerBlock(
            label = "정기 실행",
            description = "매월 1일",
            triggerKind = TriggerKind.SCHEDULED_TIME
        )
        val sampleAlgorithm = Algorithm(
            name = "샘플 알고리즘",
            description = "",
            rootBlock = sampleTrigger
        )
        return listOf(
            MarketPost(
                algorithmId = "1",
                algorithmSnapshot = sampleAlgorithm,
                authorId = "user1",
                authorName = "투자고수",
                title = "월급날 자동 분산 투자 전략",
                detailDescription = "월급 수령 시 생활비 50%, 주식 30%, 비상금 20%로 자동 분배",
                tags = listOf("자동이체", "분산투자", "초보자"),
                likes = 128,
                downloads = 342,
                verifiedReturns = mapOf(
                    BacktestPeriod.ONE_MONTH to 2.3,
                    BacktestPeriod.THREE_MONTHS to 7.8,
                    BacktestPeriod.ONE_YEAR to 23.4,
                    BacktestPeriod.THREE_YEARS to 89.2
                ),
                verifiedMaxDrawdown = 15.2,
                verifiedSharpeRatio = 1.43
            ),
            MarketPost(
                algorithmId = "2",
                algorithmSnapshot = sampleAlgorithm,
                authorId = "user2",
                authorName = "퀀트마스터",
                title = "200일 이평선 기반 ETF 전략",
                detailDescription = "KOSPI200 ETF가 200일 이평선 위일 때만 보유, 아래면 현금 보유",
                tags = listOf("ETF", "이동평균", "모멘텀"),
                likes = 256,
                downloads = 891,
                verifiedReturns = mapOf(
                    BacktestPeriod.ONE_YEAR to 18.7,
                    BacktestPeriod.THREE_YEARS to 45.3
                ),
                verifiedMaxDrawdown = 8.9,
                verifiedSharpeRatio = 1.87
            )
        )
    }

    private fun generateSampleTemplates(): List<MarketPost> {
        val sampleTrigger = TriggerBlock(
            label = "정기 실행",
            description = "매월 1일",
            triggerKind = TriggerKind.SCHEDULED_TIME
        )
        val sampleAlgorithm = Algorithm(
            name = "템플릿",
            description = "",
            rootBlock = sampleTrigger
        )
        return listOf(
            MarketPost(
                algorithmId = "t1",
                algorithmSnapshot = sampleAlgorithm,
                authorId = "system",
                authorName = "AM Solution",
                title = "정액 적립식 투자 (DCA)",
                detailDescription = "매월 일정 금액을 분할 매수하는 달러 코스트 애버리징 전략",
                tags = listOf("DCA", "적립식"),
                likes = 0,
                downloads = 0,
                verifiedReturns = emptyMap()
            ),
            MarketPost(
                algorithmId = "t2",
                algorithmSnapshot = sampleAlgorithm,
                authorId = "system",
                authorName = "AM Solution",
                title = "포트폴리오 리밸런싱",
                detailDescription = "목표 자산 비율에서 5% 이상 이탈 시 자동 리밸런싱",
                tags = listOf("리밸런싱", "자산배분"),
                likes = 0,
                downloads = 0,
                verifiedReturns = emptyMap()
            )
        )
    }
}

class MockHistoricalDataRepository : HistoricalDataRepository {
    override suspend fun fetchHistoricalData(
        assetIds: List<String>,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Map<String, Map<LocalDateTime, Double>> {
        return assetIds.associateWith { assetId ->
            val prices = mutableMapOf<LocalDateTime, Double>()
            var date = startDate
            var price = when (assetId) {
                "AAPL" -> 150.0
                "TSLA" -> 200.0
                else -> 100.0
            }
            while (date.isBefore(endDate)) {
                price *= (1 + Random.nextDouble(-0.015, 0.018))
                prices[date] = price
                date = date.plusDays(1)
            }
            prices
        }
    }

    override suspend fun getBenchmarkReturn(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        benchmarkIndex: String
    ): Double {
        // KOSPI 연 평균 수익률 약 8%로 가정
        val years = startDate.until(endDate, java.time.temporal.ChronoUnit.DAYS) / 365.0
        return 8.0 * years + Random.nextDouble(-3.0, 3.0)
    }
}
