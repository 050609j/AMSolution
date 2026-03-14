package com.amsolution.data.models

/**
 * 블록 팔레트에서 드래그해서 사용할 수 있는 블록 템플릿
 * 실제 Block 인스턴스를 생성하기 위한 메타데이터
 */
data class BlockTemplate(
    val id: String,
    val type: BlockType,
    val label: String,
    val description: String,
    val iconName: String,           // Material Icon 이름
    val color: Long,                // ARGB 색상 (Long)
    val parameterDefs: List<ParamDef>,
    val triggerKind: TriggerKind? = null,
    val conditionKind: ConditionKind? = null,
    val actionKind: ActionKind? = null
)

data class ParamDef(
    val key: String,
    val displayName: String,
    val paramType: ParamType,
    val isRequired: Boolean = true,
    val defaultValue: BlockParam? = null,
    val hint: String = ""
)

enum class ParamType {
    STRING,
    NUMBER,
    PERCENT,
    ASSET,
    ACCOUNT,
    EXPRESSION,
    CONDITION_OPERATOR,
    TIME,
    BOOLEAN
}

/**
 * 사전 정의된 블록 템플릿 카탈로그
 */
object BlockCatalog {

    // ==================== TRIGGER TEMPLATES ====================
    val TRIGGER_DEPOSIT_RECEIVED = BlockTemplate(
        id = "trigger_deposit_received",
        type = BlockType.TRIGGER,
        label = "입금 수신",
        description = "특정 계좌에 입금이 발생했을 때",
        iconName = "account_balance",
        color = 0xFF1976D2,  // Blue
        parameterDefs = listOf(
            ParamDef("account", "계좌", ParamType.ACCOUNT, hint = "모니터링할 계좌를 선택하세요"),
            ParamDef("minAmount", "최소 입금액", ParamType.NUMBER, isRequired = false, hint = "0이면 모든 입금에 반응")
        ),
        triggerKind = TriggerKind.DEPOSIT_RECEIVED
    )

    val TRIGGER_PRICE_DROP = BlockTemplate(
        id = "trigger_price_drop",
        type = BlockType.TRIGGER,
        label = "가격 하락",
        description = "자산 가격이 특정 % 하락했을 때",
        iconName = "trending_down",
        color = 0xFFD32F2F,  // Red
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET, hint = "모니터링할 주식/코인을 선택하세요"),
            ParamDef("dropPercent", "하락률", ParamType.PERCENT, hint = "예: 5 = 5% 하락"),
            ParamDef("referenceType", "기준", ParamType.STRING, defaultValue = BlockParam.StringParam("전일 종가"), hint = "하락 기준점")
        ),
        triggerKind = TriggerKind.PRICE_PERCENT_DROP
    )

    val TRIGGER_PRICE_RISE = BlockTemplate(
        id = "trigger_price_rise",
        type = BlockType.TRIGGER,
        label = "가격 상승",
        description = "자산 가격이 특정 % 상승했을 때",
        iconName = "trending_up",
        color = 0xFF388E3C,  // Green
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET),
            ParamDef("risePercent", "상승률", ParamType.PERCENT, hint = "예: 5 = 5% 상승")
        ),
        triggerKind = TriggerKind.PRICE_PERCENT_RISE
    )

    val TRIGGER_SCHEDULED = BlockTemplate(
        id = "trigger_scheduled",
        type = BlockType.TRIGGER,
        label = "정기 실행",
        description = "매일/매주/매월 정해진 시간에 실행",
        iconName = "schedule",
        color = 0xFF7B1FA2,  // Purple
        parameterDefs = listOf(
            ParamDef("schedule", "실행 일정", ParamType.TIME, hint = "예: 매월 1일, 매주 월요일")
        ),
        triggerKind = TriggerKind.SCHEDULED_TIME
    )

    val TRIGGER_MOVING_AVERAGE_CROSS = BlockTemplate(
        id = "trigger_ma_cross",
        type = BlockType.TRIGGER,
        label = "이동평균선 교차",
        description = "단기/장기 이동평균선이 교차할 때",
        iconName = "show_chart",
        color = 0xFFF57C00,  // Orange
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET),
            ParamDef("shortPeriod", "단기 이동평균", ParamType.NUMBER, defaultValue = BlockParam.NumberParam(50.0), hint = "일"),
            ParamDef("longPeriod", "장기 이동평균", ParamType.NUMBER, defaultValue = BlockParam.NumberParam(200.0), hint = "일"),
            ParamDef("crossType", "교차 유형", ParamType.STRING, hint = "골든크로스 / 데드크로스")
        ),
        triggerKind = TriggerKind.MOVING_AVERAGE_CROSS
    )

    val TRIGGER_PORTFOLIO_DRIFT = BlockTemplate(
        id = "trigger_portfolio_drift",
        type = BlockType.TRIGGER,
        label = "포트폴리오 이탈",
        description = "포트폴리오 비율이 목표에서 이탈했을 때",
        iconName = "pie_chart",
        color = 0xFF0097A7,  // Cyan
        parameterDefs = listOf(
            ParamDef("driftPercent", "허용 이탈률", ParamType.PERCENT, defaultValue = BlockParam.PercentParam(5.0), hint = "예: 5%")
        ),
        triggerKind = TriggerKind.PORTFOLIO_REBALANCE
    )

    val TRIGGER_DIVIDEND = BlockTemplate(
        id = "trigger_dividend",
        type = BlockType.TRIGGER,
        label = "배당금 수령",
        description = "배당금이 지급될 때",
        iconName = "payments",
        color = 0xFF00897B,  // Teal
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET, isRequired = false, hint = "비워두면 모든 배당금")
        ),
        triggerKind = TriggerKind.DIVIDEND_RECEIVED
    )

    // ==================== CONDITION TEMPLATES ====================
    val CONDITION_BALANCE_CHECK = BlockTemplate(
        id = "condition_balance_check",
        type = BlockType.CONDITION,
        label = "잔고 확인",
        description = "특정 계좌의 잔고를 기준값과 비교",
        iconName = "account_balance_wallet",
        color = 0xFF1565C0,  // Dark Blue
        parameterDefs = listOf(
            ParamDef("account", "계좌", ParamType.ACCOUNT),
            ParamDef("operator", "비교 연산", ParamType.CONDITION_OPERATOR),
            ParamDef("amount", "금액", ParamType.NUMBER, hint = "비교할 금액 (원)")
        ),
        conditionKind = ConditionKind.ACCOUNT_BALANCE_COMPARISON
    )

    val CONDITION_BALANCE_SUFFICIENT = BlockTemplate(
        id = "condition_balance_sufficient",
        type = BlockType.CONDITION,
        label = "잔고 충분 여부",
        description = "거래에 필요한 금액이 계좌에 충분한지 확인",
        iconName = "check_circle",
        color = 0xFF2E7D32,  // Dark Green
        parameterDefs = listOf(
            ParamDef("account", "계좌", ParamType.ACCOUNT),
            ParamDef("requiredAmount", "필요 금액", ParamType.EXPRESSION, hint = "예: (매수가) × (수량) + (수수료)")
        ),
        conditionKind = ConditionKind.BALANCE_SUFFICIENT
    )

    val CONDITION_PRICE_VS_MA = BlockTemplate(
        id = "condition_price_vs_ma",
        type = BlockType.CONDITION,
        label = "이동평균선 위치",
        description = "현재 가격이 이동평균선 위/아래인지 확인",
        iconName = "trending_flat",
        color = 0xFFE65100,  // Dark Orange
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET),
            ParamDef("maPeriod", "이동평균 기간", ParamType.NUMBER, defaultValue = BlockParam.NumberParam(200.0), hint = "일"),
            ParamDef("position", "위치", ParamType.STRING, hint = "위 / 아래")
        ),
        conditionKind = ConditionKind.ASSET_ABOVE_MOVING_AVERAGE
    )

    val CONDITION_CURRENCY_BALANCE = BlockTemplate(
        id = "condition_currency_balance",
        type = BlockType.CONDITION,
        label = "외화 잔고 확인",
        description = "증권 계좌의 외화(달러 등) 잔고 확인",
        iconName = "currency_exchange",
        color = 0xFF4527A0,  // Deep Purple
        parameterDefs = listOf(
            ParamDef("account", "계좌", ParamType.ACCOUNT),
            ParamDef("currency", "통화", ParamType.STRING, defaultValue = BlockParam.StringParam("USD")),
            ParamDef("requiredAmount", "필요 금액", ParamType.EXPRESSION)
        ),
        conditionKind = ConditionKind.CURRENCY_BALANCE_SUFFICIENT
    )

    val CONDITION_HOLDING_CHECK = BlockTemplate(
        id = "condition_holding_check",
        type = BlockType.CONDITION,
        label = "자산 보유 여부",
        description = "특정 자산을 보유하고 있는지 확인",
        iconName = "inventory",
        color = 0xFF37474F,  // Blue Grey
        parameterDefs = listOf(
            ParamDef("asset", "자산", ParamType.ASSET),
            ParamDef("minQuantity", "최소 수량", ParamType.NUMBER, defaultValue = BlockParam.NumberParam(1.0))
        ),
        conditionKind = ConditionKind.ASSET_HOLDING_CHECK
    )

    // ==================== ACTION TEMPLATES ====================
    val ACTION_TRANSFER_PERCENT = BlockTemplate(
        id = "action_transfer_percent",
        type = BlockType.ACTION,
        label = "입금액 비율 이체",
        description = "입금액의 N%를 다른 계좌로 이체",
        iconName = "swap_horiz",
        color = 0xFF00695C,  // Teal Dark
        parameterDefs = listOf(
            ParamDef("fromAccount", "출금 계좌", ParamType.ACCOUNT),
            ParamDef("toAccount", "입금 계좌", ParamType.ACCOUNT),
            ParamDef("percent", "비율", ParamType.PERCENT, hint = "입금액의 몇 %를 이체할지")
        ),
        actionKind = ActionKind.TRANSFER_PERCENT_OF_DEPOSIT
    )

    val ACTION_TRANSFER_FIXED = BlockTemplate(
        id = "action_transfer_fixed",
        type = BlockType.ACTION,
        label = "고정 금액 이체",
        description = "특정 계좌로 고정 금액을 이체",
        iconName = "send",
        color = 0xFF1B5E20,  // Dark Green
        parameterDefs = listOf(
            ParamDef("fromAccount", "출금 계좌", ParamType.ACCOUNT),
            ParamDef("toAccount", "입금 계좌", ParamType.ACCOUNT),
            ParamDef("amount", "금액", ParamType.EXPRESSION, hint = "이체할 금액 (원)")
        ),
        actionKind = ActionKind.TRANSFER_FIXED_AMOUNT
    )

    val ACTION_BUY_MARKET = BlockTemplate(
        id = "action_buy_market",
        type = BlockType.ACTION,
        label = "시장가 매수",
        description = "현재 시장가로 자산을 매수",
        iconName = "add_shopping_cart",
        color = 0xFF1A237E,  // Indigo Dark
        parameterDefs = listOf(
            ParamDef("account", "증권 계좌", ParamType.ACCOUNT),
            ParamDef("asset", "매수 자산", ParamType.ASSET),
            ParamDef("quantity", "수량", ParamType.EXPRESSION, hint = "주/개")
        ),
        actionKind = ActionKind.BUY_ASSET_MARKET
    )

    val ACTION_SELL_MARKET = BlockTemplate(
        id = "action_sell_market",
        type = BlockType.ACTION,
        label = "시장가 매도",
        description = "현재 시장가로 자산을 매도",
        iconName = "remove_shopping_cart",
        color = 0xFF880E4F,  // Pink Dark
        parameterDefs = listOf(
            ParamDef("account", "증권 계좌", ParamType.ACCOUNT),
            ParamDef("asset", "매도 자산", ParamType.ASSET),
            ParamDef("quantity", "수량", ParamType.EXPRESSION, hint = "주/개 (전량: -1)")
        ),
        actionKind = ActionKind.SELL_ASSET_MARKET
    )

    val ACTION_EXCHANGE_CURRENCY = BlockTemplate(
        id = "action_exchange",
        type = BlockType.ACTION,
        label = "환전",
        description = "계좌 내에서 원화를 외화로 (또는 반대로) 환전",
        iconName = "currency_exchange",
        color = 0xFF4A148C,  // Purple Dark
        parameterDefs = listOf(
            ParamDef("account", "증권 계좌", ParamType.ACCOUNT),
            ParamDef("fromCurrency", "변환 전 통화", ParamType.STRING, defaultValue = BlockParam.StringParam("KRW")),
            ParamDef("toCurrency", "변환 후 통화", ParamType.STRING, defaultValue = BlockParam.StringParam("USD")),
            ParamDef("amount", "금액", ParamType.EXPRESSION, hint = "변환 전 통화 기준 금액")
        ),
        actionKind = ActionKind.EXCHANGE_CURRENCY
    )

    val ACTION_NOTIFY = BlockTemplate(
        id = "action_notify",
        type = BlockType.ACTION,
        label = "알림 발송",
        description = "앱 푸시 알림 또는 메시지 전송",
        iconName = "notifications",
        color = 0xFFE65100,  // Deep Orange
        parameterDefs = listOf(
            ParamDef("message", "알림 내용", ParamType.STRING, hint = "전송할 메시지")
        ),
        actionKind = ActionKind.SEND_NOTIFICATION
    )

    val ACTION_LOG_ERROR = BlockTemplate(
        id = "action_log_error",
        type = BlockType.ACTION,
        label = "오류 기록",
        description = "실패한 원인을 기록하고 알림",
        iconName = "error",
        color = 0xFFB71C1C,  // Red Dark
        parameterDefs = listOf(
            ParamDef("message", "오류 메시지", ParamType.STRING, hint = "사용자에게 표시할 오류 설명")
        ),
        actionKind = ActionKind.LOG_ERROR
    )

    val ACTION_BUY_FIXED_AMOUNT = BlockTemplate(
        id = "action_buy_fixed_amount",
        type = BlockType.ACTION,
        label = "금액 기준 매수",
        description = "특정 금액어치 자산을 시장가로 매수",
        iconName = "paid",
        color = 0xFF0D47A1,  // Blue Dark
        parameterDefs = listOf(
            ParamDef("account", "증권 계좌", ParamType.ACCOUNT),
            ParamDef("asset", "매수 자산", ParamType.ASSET),
            ParamDef("amount", "금액", ParamType.EXPRESSION, hint = "투자할 금액")
        ),
        actionKind = ActionKind.BUY_ASSET_FIXED_AMOUNT
    )

    val ACTION_REBALANCE = BlockTemplate(
        id = "action_rebalance",
        type = BlockType.ACTION,
        label = "포트폴리오 리밸런싱",
        description = "목표 비율에 맞게 자산을 자동으로 재조정",
        iconName = "balance",
        color = 0xFF006064,  // Cyan Dark
        parameterDefs = listOf(
            ParamDef("account", "증권 계좌", ParamType.ACCOUNT)
        ),
        actionKind = ActionKind.REBALANCE_PORTFOLIO
    )

    // 전체 카탈로그
    val ALL_TRIGGERS = listOf(
        TRIGGER_DEPOSIT_RECEIVED,
        TRIGGER_PRICE_DROP,
        TRIGGER_PRICE_RISE,
        TRIGGER_SCHEDULED,
        TRIGGER_MOVING_AVERAGE_CROSS,
        TRIGGER_PORTFOLIO_DRIFT,
        TRIGGER_DIVIDEND
    )

    val ALL_CONDITIONS = listOf(
        CONDITION_BALANCE_CHECK,
        CONDITION_BALANCE_SUFFICIENT,
        CONDITION_PRICE_VS_MA,
        CONDITION_CURRENCY_BALANCE,
        CONDITION_HOLDING_CHECK
    )

    val ALL_ACTIONS = listOf(
        ACTION_TRANSFER_PERCENT,
        ACTION_TRANSFER_FIXED,
        ACTION_BUY_MARKET,
        ACTION_SELL_MARKET,
        ACTION_EXCHANGE_CURRENCY,
        ACTION_NOTIFY,
        ACTION_LOG_ERROR,
        ACTION_BUY_FIXED_AMOUNT,
        ACTION_REBALANCE
    )
}
