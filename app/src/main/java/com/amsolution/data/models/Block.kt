package com.amsolution.data.models

import java.util.UUID

/**
 * 블록 코딩의 핵심 추상 모델.
 * 모든 블록은 Trigger, Condition, Action 중 하나의 타입을 가집니다.
 */
sealed class Block {
    abstract val id: String
    abstract val type: BlockType
    abstract val label: String
    abstract val description: String
    abstract val params: Map<String, BlockParam>
    abstract val children: List<Block>

    // 블록을 복사하면서 특정 필드만 변경하는 헬퍼
    abstract fun withChildren(children: List<Block>): Block
    abstract fun withParam(key: String, value: BlockParam): Block
}

enum class BlockType {
    TRIGGER,
    CONDITION,
    ACTION
}

/**
 * 블록 파라미터 - 다양한 타입 지원
 */
sealed class BlockParam {
    data class StringParam(val value: String) : BlockParam()
    data class NumberParam(val value: Double) : BlockParam()
    data class PercentParam(val value: Double) : BlockParam()  // 0.0 ~ 100.0
    data class AssetParam(val assetId: String, val assetName: String, val assetType: AssetType) : BlockParam()
    data class AccountParam(val accountId: String, val accountName: String, val accountType: AccountType) : BlockParam()
    data class ExpressionParam(val expression: String, val displayText: String) : BlockParam()  // 수식 파라미터
    data class ConditionOperatorParam(val operator: ComparisonOperator) : BlockParam()
    data class TimeParam(val cronExpression: String, val displayText: String) : BlockParam()
    data class BooleanParam(val value: Boolean) : BlockParam()

    fun toDisplayString(): String = when (this) {
        is StringParam -> value
        is NumberParam -> if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
        is PercentParam -> "${value}%"
        is AssetParam -> assetName
        is AccountParam -> accountName
        is ExpressionParam -> displayText
        is ConditionOperatorParam -> operator.symbol
        is TimeParam -> displayText
        is BooleanParam -> if (value) "예" else "아니오"
    }
}

enum class AssetType {
    DOMESTIC_STOCK,    // 국내 주식
    FOREIGN_STOCK,     // 해외 주식
    CRYPTO,            // 암호화폐
    ETF,               // ETF
    FUND,              // 펀드
    BOND               // 채권
}

enum class AccountType {
    BANK,              // 은행 통장
    STOCK_BROKERAGE,   // 주식 계좌
    CRYPTO_EXCHANGE,   // 코인 거래소
    SAVINGS            // 적금/예금
}

enum class ComparisonOperator(val symbol: String, val displayText: String) {
    GREATER_THAN(">", "초과"),
    GREATER_THAN_OR_EQUAL(">=", "이상"),
    LESS_THAN("<", "미만"),
    LESS_THAN_OR_EQUAL("<=", "이하"),
    EQUAL("==", "같음"),
    NOT_EQUAL("!=", "다름")
}

// ==================== TRIGGER BLOCKS ====================

/**
 * 트리거 블록: 언제 알고리즘을 시작할지 정의
 */
data class TriggerBlock(
    override val id: String = UUID.randomUUID().toString(),
    override val label: String,
    override val description: String,
    override val params: Map<String, BlockParam> = emptyMap(),
    override val children: List<Block> = emptyList(),
    val triggerKind: TriggerKind
) : Block() {
    override val type = BlockType.TRIGGER

    override fun withChildren(children: List<Block>) = copy(children = children)
    override fun withParam(key: String, value: BlockParam) = copy(params = params + (key to value))
}

enum class TriggerKind {
    DEPOSIT_RECEIVED,          // 입금 수신 시
    WITHDRAWAL_MADE,           // 출금 시
    ASSET_PRICE_CHANGE,        // 자산 가격 변동 시
    ASSET_PRICE_ABOVE,         // 자산 가격이 특정 값 초과 시
    ASSET_PRICE_BELOW,         // 자산 가격이 특정 값 미만 시
    PRICE_PERCENT_DROP,        // 가격이 특정 % 하락 시
    PRICE_PERCENT_RISE,        // 가격이 특정 % 상승 시
    MOVING_AVERAGE_CROSS,      // 이동평균선 교차 시
    SCHEDULED_TIME,            // 정해진 시간마다
    PORTFOLIO_REBALANCE,       // 포트폴리오 비율 이탈 시
    DIVIDEND_RECEIVED,         // 배당금 수령 시
    MARKET_OPEN,               // 장 시작 시
    MARKET_CLOSE               // 장 마감 시
}

// ==================== CONDITION BLOCKS ====================

/**
 * 조건 블록: 현재 상황을 판단하는 If/Else-If/Else 구조
 */
data class ConditionBlock(
    override val id: String = UUID.randomUUID().toString(),
    override val label: String,
    override val description: String,
    override val params: Map<String, BlockParam> = emptyMap(),
    override val children: List<Block> = emptyList(),  // 조건이 참일 때 실행할 블록들
    val elseIfBranches: List<ConditionBlock> = emptyList(),
    val elseBranch: List<Block> = emptyList(),
    val conditionKind: ConditionKind,
    val conditionType: ConditionBranchType = ConditionBranchType.IF
) : Block() {
    override val type = BlockType.CONDITION

    override fun withChildren(children: List<Block>) = copy(children = children)
    override fun withParam(key: String, value: BlockParam) = copy(params = params + (key to value))
}

enum class ConditionBranchType {
    IF, ELSE_IF, ELSE
}

enum class ConditionKind {
    ACCOUNT_BALANCE_COMPARISON,    // 계좌 잔고 비교
    ASSET_PRICE_COMPARISON,        // 자산 가격 비교
    ASSET_ABOVE_MOVING_AVERAGE,    // 이동평균선 위/아래 여부
    PORTFOLIO_RATIO_CHECK,         // 포트폴리오 비율 확인
    ASSET_HOLDING_CHECK,           // 특정 자산 보유 여부
    BALANCE_SUFFICIENT,            // 잔고 충분 여부
    CURRENCY_BALANCE_SUFFICIENT,   // 외화 잔고 충분 여부
    MARKET_HOURS_CHECK,            // 장 시간 확인
    CUSTOM_EXPRESSION              // 사용자 정의 수식
}

// ==================== ACTION BLOCKS ====================

/**
 * 액션 블록: 실제로 실행할 작업
 */
data class ActionBlock(
    override val id: String = UUID.randomUUID().toString(),
    override val label: String,
    override val description: String,
    override val params: Map<String, BlockParam> = emptyMap(),
    override val children: List<Block> = emptyList(),
    val actionKind: ActionKind
) : Block() {
    override val type = BlockType.ACTION

    override fun withChildren(children: List<Block>) = copy(children = children)
    override fun withParam(key: String, value: BlockParam) = copy(params = params + (key to value))
}

enum class ActionKind {
    TRANSFER_FIXED_AMOUNT,         // 고정 금액 송금
    TRANSFER_PERCENT_OF_DEPOSIT,   // 입금액의 N% 송금
    TRANSFER_PERCENT_OF_BALANCE,   // 잔고의 N% 송금
    BUY_ASSET_MARKET,              // 시장가 매수
    BUY_ASSET_LIMIT,               // 지정가 매수
    BUY_ASSET_FIXED_AMOUNT,        // 고정 금액만큼 매수
    SELL_ASSET_MARKET,             // 시장가 매도
    SELL_ASSET_LIMIT,              // 지정가 매도
    SELL_ASSET_ALL,                // 전량 매도
    EXCHANGE_CURRENCY,             // 환전
    SEND_NOTIFICATION,             // 알림 발송
    LOG_ERROR,                     // 오류 로그 (트러블슈팅)
    REBALANCE_PORTFOLIO,           // 포트폴리오 리밸런싱
    SAVE_TO_SAVINGS,               // 적금 납입
    CANCEL_ORDER                   // 주문 취소
}
