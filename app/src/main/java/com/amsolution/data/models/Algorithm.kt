package com.amsolution.data.models

import java.time.LocalDateTime
import java.util.UUID

/**
 * 사용자가 만든 블록 알고리즘 전체를 나타내는 모델
 */
data class Algorithm(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val rootBlock: TriggerBlock,           // 최상위 트리거 블록
    val isActive: Boolean = false,         // 실제 실행 중 여부
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    val isPublished: Boolean = false,      // 커뮤니티 공유 여부
    val tags: List<String> = emptyList(),
    val backtestSummary: BacktestSummary? = null  // 최근 백테스트 결과 요약
)

/**
 * 백테스트 결과 요약 (알고리즘과 함께 저장)
 */
data class BacktestSummary(
    val totalReturnPercent: Double,        // 총 수익률 (%)
    val annualizedReturnPercent: Double,   // 연환산 수익률 (%)
    val maxDrawdownPercent: Double,        // 최대 낙폭 (%)
    val sharpeRatio: Double,               // 샤프 비율
    val winRate: Double,                   // 승률 (%)
    val totalTrades: Int,                  // 총 거래 횟수
    val testedFrom: LocalDateTime,
    val testedTo: LocalDateTime
)

/**
 * 상세 백테스트 결과
 */
data class BacktestResult(
    val id: String = UUID.randomUUID().toString(),
    val algorithmId: String,
    val algorithmName: String,

    // 기간 설정
    val startDate: LocalDateTime,
    val endDate: LocalDateTime,
    val initialCapital: Double,            // 초기 투자 금액 (원)

    // 핵심 성과 지표
    val finalPortfolioValue: Double,       // 최종 포트폴리오 가치
    val totalReturnPercent: Double,        // 총 수익률 (%)
    val annualizedReturnPercent: Double,   // 연환산 수익률 (%)
    val benchmarkReturnPercent: Double,    // 벤치마크(KOSPI/S&P500) 대비 수익률

    // 리스크 지표
    val maxDrawdownPercent: Double,        // 최대 낙폭 MDD (%)
    val maxDrawdownDuration: Int,          // 최대 낙폭 지속 기간 (일)
    val volatilityPercent: Double,         // 변동성 (연율화 표준편차 %)
    val sharpeRatio: Double,               // 샤프 비율
    val sortinoRatio: Double,              // 소르티노 비율
    val calmarRatio: Double,               // 칼마 비율

    // 거래 통계
    val totalTrades: Int,                  // 총 거래 횟수
    val winTrades: Int,                    // 수익 거래 횟수
    val lossTrades: Int,                   // 손실 거래 횟수
    val winRate: Double,                   // 승률 (%)
    val avgWinPercent: Double,             // 평균 수익률 (%)
    val avgLossPercent: Double,            // 평균 손실률 (%)
    val profitFactor: Double,              // 수익 팩터

    // 시계열 데이터 (차트용)
    val portfolioValueTimeSeries: List<TimeSeriesPoint>,
    val drawdownTimeSeries: List<TimeSeriesPoint>,

    // 거래 내역
    val tradeHistory: List<TradeRecord>,

    val createdAt: LocalDateTime = LocalDateTime.now(),
    val executionTimeMs: Long = 0
)

data class TimeSeriesPoint(
    val timestamp: LocalDateTime,
    val value: Double
)

data class TradeRecord(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: LocalDateTime,
    val actionKind: ActionKind,
    val assetId: String = "",
    val assetName: String = "",
    val quantity: Double = 0.0,
    val price: Double = 0.0,
    val totalAmount: Double = 0.0,
    val currency: String = "KRW",
    val fee: Double = 0.0,
    val triggerDescription: String = "",   // 어떤 트리거로 실행됐는지
    val success: Boolean = true,
    val errorMessage: String = ""
)

/**
 * 커뮤니티 마켓에 올라온 알고리즘 게시글
 */
data class MarketPost(
    val id: String = UUID.randomUUID().toString(),
    val algorithmId: String,
    val algorithmSnapshot: Algorithm,      // 공유 시점의 알고리즘 스냅샷
    val authorId: String,
    val authorName: String,
    val title: String,
    val detailDescription: String,
    val tags: List<String> = emptyList(),
    val likes: Int = 0,
    val downloads: Int = 0,
    val createdAt: LocalDateTime = LocalDateTime.now(),

    // 공개 백테스트 성과 (검증된 것)
    val verifiedReturns: Map<BacktestPeriod, Double> = emptyMap(),  // 기간별 수익률
    val verifiedMaxDrawdown: Double = 0.0,
    val verifiedSharpeRatio: Double = 0.0
)

enum class BacktestPeriod(val displayName: String, val months: Int) {
    ONE_MONTH("1개월", 1),
    THREE_MONTHS("3개월", 3),
    SIX_MONTHS("6개월", 6),
    ONE_YEAR("1년", 12),
    THREE_YEARS("3년", 36)
}

/**
 * 연결된 금융 계좌 정보
 */
data class ConnectedAccount(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val accountType: AccountType,
    val institution: String,           // 은행/증권사명
    val maskedAccountNumber: String,   // 마스킹된 계좌번호
    val balance: Double = 0.0,
    val currency: String = "KRW",
    val isActive: Boolean = true,
    val lastSyncedAt: LocalDateTime? = null
)

/**
 * 실행 로그 (알고리즘이 실제로 실행될 때의 기록)
 */
data class ExecutionLog(
    val id: String = UUID.randomUUID().toString(),
    val algorithmId: String,
    val algorithmName: String,
    val triggeredAt: LocalDateTime,
    val completedAt: LocalDateTime? = null,
    val status: ExecutionStatus,
    val triggerDescription: String,
    val executedActions: List<TradeRecord> = emptyList(),
    val errorMessage: String? = null
)

enum class ExecutionStatus {
    RUNNING,
    SUCCESS,
    PARTIAL_SUCCESS,
    FAILED
}
