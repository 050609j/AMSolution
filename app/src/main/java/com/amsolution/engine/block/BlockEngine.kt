package com.amsolution.engine.block

import com.amsolution.data.models.*
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 블록 알고리즘 실행 엔진.
 * Trigger -> Condition -> Action 흐름을 재귀적으로 평가하고 실행합니다.
 */
@Singleton
class BlockEngine @Inject constructor(
    private val financeDataProvider: FinanceDataProvider,
    private val accountDataProvider: AccountDataProvider,
    private val actionExecutor: ActionExecutor
) {
    /**
     * 트리거 이벤트가 발생했을 때 알고리즘을 실행합니다.
     * @param algorithm 실행할 알고리즘
     * @param triggerEvent 발생한 트리거 이벤트
     * @param dryRun true이면 실제로 거래를 실행하지 않음 (백테스트/미리보기)
     */
    suspend fun execute(
        algorithm: Algorithm,
        triggerEvent: TriggerEvent,
        dryRun: Boolean = false
    ): ExecutionResult {
        val context = ExecutionContext(
            triggerEvent = triggerEvent,
            dryRun = dryRun,
            startedAt = LocalDateTime.now(),
            financeDataProvider = financeDataProvider,
            accountDataProvider = accountDataProvider
        )

        return try {
            val actions = evaluateTrigger(algorithm.rootBlock, context)
            val results = if (!dryRun) {
                actions.map { actionExecutor.execute(it, context) }
            } else {
                actions.map { ActionResult(action = it, success = true, dryRun = true) }
            }

            ExecutionResult(
                algorithmId = algorithm.id,
                triggerEvent = triggerEvent,
                executedActions = results,
                success = results.all { it.success },
                completedAt = LocalDateTime.now()
            )
        } catch (e: Exception) {
            ExecutionResult(
                algorithmId = algorithm.id,
                triggerEvent = triggerEvent,
                executedActions = emptyList(),
                success = false,
                errorMessage = e.message ?: "알 수 없는 오류",
                completedAt = LocalDateTime.now()
            )
        }
    }

    /**
     * 트리거 블록이 현재 이벤트와 일치하는지 확인 후 자식 블록 평가
     */
    private suspend fun evaluateTrigger(
        trigger: TriggerBlock,
        context: ExecutionContext
    ): List<ResolvedAction> {
        if (!matchesTrigger(trigger, context.triggerEvent)) return emptyList()
        return evaluateBlocks(trigger.children, context)
    }

    /**
     * 블록 리스트를 순서대로 평가하여 실행할 Action 목록 반환
     */
    private suspend fun evaluateBlocks(
        blocks: List<Block>,
        context: ExecutionContext
    ): List<ResolvedAction> {
        val actions = mutableListOf<ResolvedAction>()
        for (block in blocks) {
            when (block) {
                is ConditionBlock -> actions.addAll(evaluateCondition(block, context))
                is ActionBlock -> actions.add(resolveAction(block, context))
                is TriggerBlock -> { /* 트리거는 중첩 불가 */ }
            }
        }
        return actions
    }

    /**
     * 조건 블록 평가: If -> Else-If -> Else 순서로 평가
     */
    private suspend fun evaluateCondition(
        condition: ConditionBlock,
        context: ExecutionContext
    ): List<ResolvedAction> {
        if (evaluateConditionExpression(condition, context)) {
            // If 조건 참: children 실행
            return evaluateBlocks(condition.children, context)
        }

        // Else-If 평가
        for (elseIf in condition.elseIfBranches) {
            if (evaluateConditionExpression(elseIf, context)) {
                return evaluateBlocks(elseIf.children, context)
            }
        }

        // Else 실행
        return evaluateBlocks(condition.elseBranch, context)
    }

    /**
     * 조건 표현식 평가 -> Boolean 반환
     */
    private suspend fun evaluateConditionExpression(
        condition: ConditionBlock,
        context: ExecutionContext
    ): Boolean {
        return when (condition.conditionKind) {
            ConditionKind.ACCOUNT_BALANCE_COMPARISON -> {
                val account = condition.params["account"] as? BlockParam.AccountParam ?: return false
                val operator = condition.params["operator"] as? BlockParam.ConditionOperatorParam ?: return false
                val amount = condition.params["amount"] as? BlockParam.NumberParam ?: return false
                val balance = context.accountDataProvider.getBalance(account.accountId)
                compareValues(balance, amount.value, operator.operator)
            }

            ConditionKind.BALANCE_SUFFICIENT -> {
                val account = condition.params["account"] as? BlockParam.AccountParam ?: return false
                val requiredExpr = condition.params["requiredAmount"] as? BlockParam.ExpressionParam ?: return false
                val balance = context.accountDataProvider.getBalance(account.accountId)
                val required = evaluateExpression(requiredExpr.expression, context)
                balance >= required
            }

            ConditionKind.CURRENCY_BALANCE_SUFFICIENT -> {
                val account = condition.params["account"] as? BlockParam.AccountParam ?: return false
                val currency = (condition.params["currency"] as? BlockParam.StringParam)?.value ?: "USD"
                val requiredExpr = condition.params["requiredAmount"] as? BlockParam.ExpressionParam ?: return false
                val balance = context.accountDataProvider.getCurrencyBalance(account.accountId, currency)
                val required = evaluateExpression(requiredExpr.expression, context)
                balance >= required
            }

            ConditionKind.ASSET_PRICE_COMPARISON -> {
                val asset = condition.params["asset"] as? BlockParam.AssetParam ?: return false
                val operator = condition.params["operator"] as? BlockParam.ConditionOperatorParam ?: return false
                val price = condition.params["price"] as? BlockParam.NumberParam ?: return false
                val currentPrice = context.financeDataProvider.getCurrentPrice(asset.assetId)
                compareValues(currentPrice, price.value, operator.operator)
            }

            ConditionKind.ASSET_ABOVE_MOVING_AVERAGE -> {
                val asset = condition.params["asset"] as? BlockParam.AssetParam ?: return false
                val period = (condition.params["maPeriod"] as? BlockParam.NumberParam)?.value?.toInt() ?: 200
                val positionStr = (condition.params["position"] as? BlockParam.StringParam)?.value ?: "위"
                val currentPrice = context.financeDataProvider.getCurrentPrice(asset.assetId)
                val ma = context.financeDataProvider.getMovingAverage(asset.assetId, period)
                if (positionStr == "위") currentPrice > ma else currentPrice < ma
            }

            ConditionKind.ASSET_HOLDING_CHECK -> {
                val asset = condition.params["asset"] as? BlockParam.AssetParam ?: return false
                val minQty = (condition.params["minQuantity"] as? BlockParam.NumberParam)?.value ?: 1.0
                val holding = context.accountDataProvider.getHoldingQuantity(asset.assetId)
                holding >= minQty
            }

            ConditionKind.PORTFOLIO_RATIO_CHECK -> {
                // TODO: 포트폴리오 비율 확인 구현
                false
            }

            ConditionKind.MARKET_HOURS_CHECK -> {
                context.financeDataProvider.isMarketOpen()
            }

            ConditionKind.CUSTOM_EXPRESSION -> {
                val expr = condition.params["expression"] as? BlockParam.ExpressionParam ?: return false
                evaluateExpression(expr.expression, context) > 0
            }
        }
    }

    /**
     * 트리거 이벤트와 블록 일치 여부 확인
     */
    private fun matchesTrigger(trigger: TriggerBlock, event: TriggerEvent): Boolean {
        return when (trigger.triggerKind) {
            TriggerKind.DEPOSIT_RECEIVED -> {
                event is TriggerEvent.DepositReceived &&
                (trigger.params["account"] as? BlockParam.AccountParam)?.accountId == event.accountId
            }
            TriggerKind.PRICE_PERCENT_DROP -> {
                event is TriggerEvent.PriceChanged &&
                (trigger.params["asset"] as? BlockParam.AssetParam)?.assetId == event.assetId &&
                event.changePercent <= -((trigger.params["dropPercent"] as? BlockParam.PercentParam)?.value ?: 0.0)
            }
            TriggerKind.PRICE_PERCENT_RISE -> {
                event is TriggerEvent.PriceChanged &&
                (trigger.params["asset"] as? BlockParam.AssetParam)?.assetId == event.assetId &&
                event.changePercent >= ((trigger.params["risePercent"] as? BlockParam.PercentParam)?.value ?: 0.0)
            }
            TriggerKind.SCHEDULED_TIME -> event is TriggerEvent.Scheduled
            TriggerKind.MOVING_AVERAGE_CROSS -> event is TriggerEvent.MovingAverageCross
            TriggerKind.PORTFOLIO_REBALANCE -> event is TriggerEvent.PortfolioDrift
            TriggerKind.DIVIDEND_RECEIVED -> event is TriggerEvent.DividendReceived
            TriggerKind.ASSET_PRICE_ABOVE -> event is TriggerEvent.PriceChanged
            TriggerKind.ASSET_PRICE_BELOW -> event is TriggerEvent.PriceChanged
            TriggerKind.ASSET_PRICE_CHANGE -> event is TriggerEvent.PriceChanged
            TriggerKind.MARKET_OPEN -> event is TriggerEvent.MarketOpen
            TriggerKind.MARKET_CLOSE -> event is TriggerEvent.MarketClose
            TriggerKind.WITHDRAWAL_MADE -> event is TriggerEvent.WithdrawalMade
        }
    }

    /**
     * 액션 블록을 실행 가능한 ResolvedAction으로 변환
     */
    private suspend fun resolveAction(
        block: ActionBlock,
        context: ExecutionContext
    ): ResolvedAction {
        return ResolvedAction(
            actionBlock = block,
            resolvedParams = resolveParams(block.params, context)
        )
    }

    /**
     * 파라미터 내 수식(ExpressionParam) 등을 실제 값으로 계산
     */
    private suspend fun resolveParams(
        params: Map<String, BlockParam>,
        context: ExecutionContext
    ): Map<String, Any> {
        return params.mapValues { (_, param) ->
            when (param) {
                is BlockParam.ExpressionParam -> evaluateExpression(param.expression, context)
                is BlockParam.NumberParam -> param.value
                is BlockParam.PercentParam -> param.value
                is BlockParam.StringParam -> param.value
                is BlockParam.AssetParam -> param
                is BlockParam.AccountParam -> param
                is BlockParam.ConditionOperatorParam -> param.operator
                is BlockParam.TimeParam -> param.cronExpression
                is BlockParam.BooleanParam -> param.value
            }
        }
    }

    /**
     * 수식 문자열을 실제 값으로 평가.
     * 예: "(매수가) × 10 + (수수료)" -> 실제 계산된 Double 값
     */
    private suspend fun evaluateExpression(expression: String, context: ExecutionContext): Double {
        // 기본 변수 치환
        var expr = expression
        context.triggerEvent.let { event ->
            if (event is TriggerEvent.DepositReceived) {
                expr = expr.replace("입금액", event.amount.toString())
            }
            if (event is TriggerEvent.PriceChanged) {
                expr = expr.replace("현재가", event.currentPrice.toString())
                expr = expr.replace("변동률", event.changePercent.toString())
            }
        }
        // 간단한 수식 파서 (실제 구현에서는 더 정교한 파서 사용)
        return try {
            ExpressionParser.evaluate(expr)
        } catch (e: Exception) {
            0.0
        }
    }

    private fun compareValues(actual: Double, target: Double, operator: ComparisonOperator): Boolean {
        return when (operator) {
            ComparisonOperator.GREATER_THAN -> actual > target
            ComparisonOperator.GREATER_THAN_OR_EQUAL -> actual >= target
            ComparisonOperator.LESS_THAN -> actual < target
            ComparisonOperator.LESS_THAN_OR_EQUAL -> actual <= target
            ComparisonOperator.EQUAL -> actual == target
            ComparisonOperator.NOT_EQUAL -> actual != target
        }
    }
}

/**
 * 실행 컨텍스트 - 알고리즘 실행 중 공유되는 상태
 */
data class ExecutionContext(
    val triggerEvent: TriggerEvent,
    val dryRun: Boolean,
    val startedAt: LocalDateTime,
    val financeDataProvider: FinanceDataProvider,
    val accountDataProvider: AccountDataProvider,
    val variables: MutableMap<String, Any> = mutableMapOf()
)

/**
 * 트리거 이벤트 타입들
 */
sealed class TriggerEvent {
    data class DepositReceived(
        val accountId: String,
        val amount: Double,
        val currency: String = "KRW",
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    data class WithdrawalMade(
        val accountId: String,
        val amount: Double,
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    data class PriceChanged(
        val assetId: String,
        val assetName: String,
        val currentPrice: Double,
        val previousPrice: Double,
        val changePercent: Double,
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    data class MovingAverageCross(
        val assetId: String,
        val crossType: String,  // "golden" or "dead"
        val shortPeriod: Int,
        val longPeriod: Int,
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    data class Scheduled(
        val scheduledTime: LocalDateTime,
        val cronExpression: String
    ) : TriggerEvent()

    data class PortfolioDrift(
        val driftPercent: Double,
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    data class DividendReceived(
        val assetId: String,
        val amount: Double,
        val currency: String = "KRW",
        val timestamp: LocalDateTime = LocalDateTime.now()
    ) : TriggerEvent()

    object MarketOpen : TriggerEvent()
    object MarketClose : TriggerEvent()
}

data class ResolvedAction(
    val actionBlock: ActionBlock,
    val resolvedParams: Map<String, Any>
)

data class ExecutionResult(
    val algorithmId: String,
    val triggerEvent: TriggerEvent,
    val executedActions: List<ActionResult>,
    val success: Boolean,
    val errorMessage: String? = null,
    val completedAt: LocalDateTime
)

data class ActionResult(
    val action: ResolvedAction,
    val success: Boolean,
    val dryRun: Boolean = false,
    val resultMessage: String = "",
    val errorMessage: String? = null
)

/**
 * 수식 파서 (기본 사칙연산 지원)
 */
object ExpressionParser {
    fun evaluate(expression: String): Double {
        return try {
            // 기본적인 수식 평가 (ScriptEngine 대신 직접 구현)
            val cleaned = expression.replace("\\s".toRegex(), "")
                .replace("×", "*")
                .replace("÷", "/")
            SimpleArithmetic.evaluate(cleaned)
        } catch (e: Exception) {
            0.0
        }
    }
}

object SimpleArithmetic {
    fun evaluate(expr: String): Double {
        var pos = 0

        fun parseNumber(): Double {
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.' || expr[pos] == '-')) pos++
            return expr.substring(start, pos).toDouble()
        }

        fun parseFactor(): Double {
            if (pos < expr.length && expr[pos] == '(') {
                pos++ // skip '('
                val result = parseExpr()
                pos++ // skip ')'
                return result
            }
            return parseNumber()
        }

        fun parseTerm(): Double {
            var result = parseFactor()
            while (pos < expr.length && (expr[pos] == '*' || expr[pos] == '/')) {
                val op = expr[pos++]
                val right = parseFactor()
                result = if (op == '*') result * right else result / right
            }
            return result
        }

        fun parseExpr(): Double {
            var result = parseTerm()
            while (pos < expr.length && (expr[pos] == '+' || expr[pos] == '-')) {
                val op = expr[pos++]
                val right = parseTerm()
                result = if (op == '+') result + right else result - right
            }
            return result
        }

        return parseExpr()
    }
}
