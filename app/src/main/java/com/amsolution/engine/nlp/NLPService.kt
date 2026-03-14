package com.amsolution.engine.nlp

import com.amsolution.data.models.*
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 자연어 -> 블록 코드 변환 서비스.
 * Anthropic Claude API를 사용하여 사용자의 자연어 전략을
 * Trigger/Condition/Action 블록 구조로 변환합니다.
 */
@Singleton
class NLPService @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val apiKey: String
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val baseUrl = "https://api.anthropic.com/v1/messages"

    /**
     * 자연어 전략을 블록 구조로 변환합니다.
     * @param naturalLanguageInput 사용자 입력 텍스트
     * @param connectedAccounts 현재 연결된 계좌 목록 (컨텍스트용)
     * @return 변환 결과 Flow (스트리밍 지원)
     */
    fun convertToBlocks(
        naturalLanguageInput: String,
        connectedAccounts: List<String> = emptyList()
    ): Flow<NLPConversionState> = flow {
        emit(NLPConversionState.Loading("자연어를 분석 중..."))

        val systemPrompt = buildSystemPrompt(connectedAccounts)
        val userPrompt = buildUserPrompt(naturalLanguageInput)

        val requestBody = ClaudeRequest(
            model = "claude-sonnet-4-6",
            maxTokens = 4096,
            system = systemPrompt,
            messages = listOf(
                ClaudeMessage(role = "user", content = userPrompt)
            )
        )

        val adapter = moshi.adapter(ClaudeRequest::class.java)
        val json = adapter.toJson(requestBody)

        val httpRequest = Request.Builder()
            .url(baseUrl)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        emit(NLPConversionState.Loading("블록 구조 생성 중..."))

        val response = okHttpClient.newCall(httpRequest).execute()

        if (!response.isSuccessful) {
            emit(NLPConversionState.Error("API 오류: ${response.code} ${response.message}"))
            return@flow
        }

        val responseBody = response.body?.string() ?: run {
            emit(NLPConversionState.Error("빈 응답 수신"))
            return@flow
        }

        val responseAdapter = moshi.adapter(ClaudeResponse::class.java)
        val claudeResponse = responseAdapter.fromJson(responseBody) ?: run {
            emit(NLPConversionState.Error("응답 파싱 실패"))
            return@flow
        }

        val content = claudeResponse.content.firstOrNull()?.text ?: run {
            emit(NLPConversionState.Error("응답 내용 없음"))
            return@flow
        }

        // JSON 블록 구조 파싱
        try {
            val blockStructure = parseBlockStructureFromResponse(content)
            emit(NLPConversionState.Success(
                blocks = blockStructure,
                explanation = extractExplanation(content),
                rawResponse = content
            ))
        } catch (e: Exception) {
            emit(NLPConversionState.Error("블록 변환 실패: ${e.message}"))
        }
    }

    private fun buildSystemPrompt(connectedAccounts: List<String>): String {
        val accountsStr = if (connectedAccounts.isEmpty()) "없음"
        else connectedAccounts.joinToString(", ")

        return """
당신은 자산 관리 앱의 블록 코딩 전문가입니다.
사용자가 자연어로 자산 관리 전략을 설명하면, 이를 정확하게 Trigger-Condition-Action 블록 구조의 JSON으로 변환해야 합니다.

## 블록 타입

### Trigger (트리거) - 언제 실행할지
- DEPOSIT_RECEIVED: 입금 수신 (params: accountId, minAmount?)
- PRICE_PERCENT_DROP: 가격 하락 % (params: assetId, dropPercent, referenceType)
- PRICE_PERCENT_RISE: 가격 상승 % (params: assetId, risePercent)
- SCHEDULED_TIME: 정기 실행 (params: cronExpression)
- MOVING_AVERAGE_CROSS: 이동평균선 교차 (params: assetId, shortPeriod, longPeriod, crossType)
- PORTFOLIO_REBALANCE: 포트폴리오 이탈 (params: driftPercent)
- DIVIDEND_RECEIVED: 배당금 수령 (params: assetId?)

### Condition (조건) - 상황 판단
- ACCOUNT_BALANCE_COMPARISON: 계좌 잔고 비교 (params: accountId, operator, amount)
- BALANCE_SUFFICIENT: 잔고 충분 여부 (params: accountId, requiredExpression)
- CURRENCY_BALANCE_SUFFICIENT: 외화 잔고 충분 여부 (params: accountId, currency, requiredExpression)
- ASSET_ABOVE_MOVING_AVERAGE: 이동평균선 위/아래 (params: assetId, period, isAbove)
- ASSET_HOLDING_CHECK: 자산 보유 여부 (params: assetId, minQuantity)

### Action (액션) - 실제 실행
- TRANSFER_PERCENT_OF_DEPOSIT: 입금액 비율 이체 (params: fromAccountId, toAccountId, percent)
- TRANSFER_FIXED_AMOUNT: 고정 금액 이체 (params: fromAccountId, toAccountId, amountExpression)
- BUY_ASSET_MARKET: 시장가 매수 (params: accountId, assetId, quantity)
- SELL_ASSET_MARKET: 시장가 매도 (params: accountId, assetId, quantity)
- EXCHANGE_CURRENCY: 환전 (params: accountId, fromCurrency, toCurrency, amountExpression)
- SEND_NOTIFICATION: 알림 발송 (params: message)
- LOG_ERROR: 오류 기록 (params: message)

## 연결된 계좌
$accountsStr

## 출력 형식
반드시 다음 JSON 형식으로 출력하세요:

```json
{
  "explanation": "변환 과정 설명",
  "algorithm": {
    "name": "알고리즘 이름",
    "description": "알고리즘 설명",
    "trigger": {
      "kind": "TRIGGER_KIND",
      "label": "트리거 표시 이름",
      "params": {},
      "children": [
        {
          "blockType": "CONDITION",
          "kind": "CONDITION_KIND",
          "label": "조건 표시 이름",
          "params": {},
          "children": [...],
          "elseIfBranches": [...],
          "elseBranch": [...]
        }
      ]
    }
  }
}
```

수식 표현은 명확한 수식 문자열로 작성하세요.
예: "(현재가) * 10 + (수수료)"
수수료는 국내 주식 0.015%, 해외 주식 0.25%로 계산하세요.
""".trimIndent()
    }

    private fun buildUserPrompt(input: String): String {
        return """
다음 자산 관리 전략을 블록 코딩으로 변환해주세요:

"$input"

가능한 한 상세하고 정확하게 변환하고, 엣지 케이스(잔고 부족, 환전 필요 등)도
Else-If/Else 조건으로 처리해주세요.
""".trimIndent()
    }

    /**
     * Claude 응답에서 JSON 블록 구조를 파싱합니다.
     */
    private fun parseBlockStructureFromResponse(response: String): AlgorithmBlockStructure {
        // JSON 블록 추출
        val jsonStart = response.indexOf("```json")
        val jsonEnd = response.lastIndexOf("```")

        val jsonStr = if (jsonStart != -1 && jsonEnd > jsonStart) {
            response.substring(jsonStart + 7, jsonEnd).trim()
        } else {
            // JSON이 코드 블록 없이 직접 있는 경우
            val firstBrace = response.indexOf('{')
            val lastBrace = response.lastIndexOf('}')
            if (firstBrace != -1 && lastBrace > firstBrace) {
                response.substring(firstBrace, lastBrace + 1)
            } else {
                throw IllegalArgumentException("JSON 형식을 찾을 수 없습니다")
            }
        }

        val adapter = moshi.adapter(NLPResponseJson::class.java)
        val parsed = adapter.fromJson(jsonStr)
            ?: throw IllegalArgumentException("JSON 파싱 실패")

        return convertToBlockStructure(parsed)
    }

    private fun extractExplanation(response: String): String {
        // JSON 블록 외의 텍스트를 설명으로 추출
        val jsonStart = response.indexOf("```json")
        return if (jsonStart > 0) {
            response.substring(0, jsonStart).trim()
        } else {
            ""
        }
    }

    /**
     * NLP 응답 JSON -> 실제 Block 모델로 변환
     */
    private fun convertToBlockStructure(parsed: NLPResponseJson): AlgorithmBlockStructure {
        val triggerJson = parsed.algorithm.trigger
        val trigger = TriggerBlock(
            label = triggerJson.label,
            description = triggerJson.label,
            triggerKind = TriggerKind.valueOf(triggerJson.kind),
            params = convertParams(triggerJson.params),
            children = convertChildren(triggerJson.children ?: emptyList())
        )
        return AlgorithmBlockStructure(
            name = parsed.algorithm.name,
            description = parsed.algorithm.description,
            rootTrigger = trigger,
            explanation = parsed.explanation
        )
    }

    private fun convertChildren(childrenJson: List<BlockJson>): List<Block> {
        return childrenJson.map { blockJson ->
            when (blockJson.blockType) {
                "CONDITION" -> ConditionBlock(
                    label = blockJson.label,
                    description = blockJson.label,
                    conditionKind = ConditionKind.valueOf(blockJson.kind),
                    params = convertParams(blockJson.params ?: emptyMap()),
                    children = convertChildren(blockJson.children ?: emptyList()),
                    elseIfBranches = (blockJson.elseIfBranches ?: emptyList()).map { elseIf ->
                        ConditionBlock(
                            label = elseIf.label,
                            description = elseIf.label,
                            conditionKind = ConditionKind.valueOf(elseIf.kind),
                            params = convertParams(elseIf.params ?: emptyMap()),
                            children = convertChildren(elseIf.children ?: emptyList()),
                            conditionType = ConditionBranchType.ELSE_IF
                        )
                    },
                    elseBranch = convertChildren(blockJson.elseBranch ?: emptyList())
                )
                "ACTION" -> ActionBlock(
                    label = blockJson.label,
                    description = blockJson.label,
                    actionKind = ActionKind.valueOf(blockJson.kind),
                    params = convertParams(blockJson.params ?: emptyMap())
                )
                else -> ActionBlock(
                    label = blockJson.label,
                    description = blockJson.label,
                    actionKind = ActionKind.SEND_NOTIFICATION,
                    params = emptyMap()
                )
            }
        }
    }

    private fun convertParams(paramsJson: Map<String, Any?>): Map<String, BlockParam> {
        return paramsJson.mapNotNull { (key, value) ->
            val blockParam: BlockParam = when {
                value == null -> BlockParam.StringParam("")
                value is Double -> BlockParam.NumberParam(value)
                value is Int -> BlockParam.NumberParam(value.toDouble())
                value is Boolean -> BlockParam.BooleanParam(value)
                value is String && value.contains("Expression") -> BlockParam.ExpressionParam(value, value)
                value is String -> BlockParam.StringParam(value)
                else -> BlockParam.StringParam(value.toString())
            }
            key to blockParam
        }.toMap()
    }
}

// ==================== 상태 클래스 ====================

sealed class NLPConversionState {
    data class Loading(val message: String) : NLPConversionState()
    data class Success(
        val blocks: AlgorithmBlockStructure,
        val explanation: String,
        val rawResponse: String
    ) : NLPConversionState()
    data class Error(val message: String) : NLPConversionState()
}

data class AlgorithmBlockStructure(
    val name: String,
    val description: String,
    val rootTrigger: TriggerBlock,
    val explanation: String
)

// ==================== Claude API DTO ====================

@JsonClass(generateAdapter = true)
data class ClaudeRequest(
    val model: String,
    @Json(name = "max_tokens") val maxTokens: Int,
    val system: String,
    val messages: List<ClaudeMessage>
)

@JsonClass(generateAdapter = true)
data class ClaudeMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ClaudeResponse(
    val id: String = "",
    val content: List<ClaudeContent> = emptyList(),
    val model: String = "",
    val role: String = ""
)

@JsonClass(generateAdapter = true)
data class ClaudeContent(
    val type: String = "",
    val text: String = ""
)

// ==================== NLP 응답 JSON DTO ====================

@JsonClass(generateAdapter = true)
data class NLPResponseJson(
    val explanation: String = "",
    val algorithm: AlgorithmJson
)

@JsonClass(generateAdapter = true)
data class AlgorithmJson(
    val name: String,
    val description: String,
    val trigger: TriggerJson
)

@JsonClass(generateAdapter = true)
data class TriggerJson(
    val kind: String,
    val label: String,
    val params: Map<String, Any?> = emptyMap(),
    val children: List<BlockJson>? = null
)

@JsonClass(generateAdapter = true)
data class BlockJson(
    val blockType: String,
    val kind: String,
    val label: String,
    val params: Map<String, Any?>? = null,
    val children: List<BlockJson>? = null,
    val elseIfBranches: List<BlockJson>? = null,
    val elseBranch: List<BlockJson>? = null
)
