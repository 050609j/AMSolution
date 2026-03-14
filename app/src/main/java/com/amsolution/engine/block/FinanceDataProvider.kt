package com.amsolution.engine.block

/**
 * 금융 데이터 접근 인터페이스.
 * 실시간 가격, 이동평균, 장 운영 여부 등을 제공합니다.
 * 실제 구현체는 Yahoo Finance / Alpha Vantage / KIS Developers API 등을 사용합니다.
 */
interface FinanceDataProvider {
    suspend fun getCurrentPrice(assetId: String): Double
    suspend fun getHistoricalPrices(assetId: String, days: Int): List<Double>
    suspend fun getMovingAverage(assetId: String, period: Int): Double
    suspend fun isMarketOpen(): Boolean
    suspend fun getExchangeRate(fromCurrency: String, toCurrency: String): Double
    suspend fun getAssetInfo(assetId: String): AssetInfo?
}

data class AssetInfo(
    val id: String,
    val name: String,
    val ticker: String,
    val exchange: String,
    val currency: String,
    val currentPrice: Double,
    val dayChangePercent: Double,
    val marketCap: Double? = null
)

/**
 * 계좌 데이터 접근 인터페이스.
 * 연결된 은행/증권 계좌의 잔고, 보유 자산 등을 조회합니다.
 */
interface AccountDataProvider {
    suspend fun getBalance(accountId: String): Double
    suspend fun getCurrencyBalance(accountId: String, currency: String): Double
    suspend fun getHoldingQuantity(assetId: String): Double
    suspend fun getAccountInfo(accountId: String): AccountInfo?
    suspend fun getAllAccounts(): List<AccountInfo>
}

data class AccountInfo(
    val id: String,
    val name: String,
    val institution: String,
    val totalBalance: Double,
    val currency: String,
    val holdings: List<HoldingInfo> = emptyList()
)

data class HoldingInfo(
    val assetId: String,
    val assetName: String,
    val quantity: Double,
    val avgBuyPrice: Double,
    val currentPrice: Double,
    val currency: String = "KRW"
)

/**
 * 액션 실행 인터페이스.
 * 실제 거래 명령을 금융 API에 전달합니다.
 */
interface ActionExecutor {
    suspend fun execute(action: ResolvedAction, context: ExecutionContext): ActionResult
}
