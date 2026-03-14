package com.amsolution.ui.components.blocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.amsolution.data.models.*

/**
 * Scratch 스타일 블록 파라미터 편집 다이얼로그.
 * 블록을 더블탭하면 이 다이얼로그가 열려 파라미터를 수정합니다.
 */
@Composable
fun BlockParamEditorDialog(
    block: Block,
    template: BlockTemplate?,
    onDismiss: () -> Unit,
    onSave: (Map<String, BlockParam>) -> Unit
) {
    val blockColor = scratchBlockColor(block)
    var params by remember { mutableStateOf(block.params.toMutableMap()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column {
                // 헤더 (블록 색상)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = blockColor,
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = block.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = block.type.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                // 파라미터 편집 폼
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val paramDefs = template?.parameterDefs ?: block.params.keys.map { key ->
                        ParamDef(key = key, displayName = key, paramType = ParamType.STRING)
                    }

                    items(paramDefs) { paramDef ->
                        ParamField(
                            paramDef = paramDef,
                            currentValue = params[paramDef.key],
                            blockColor = blockColor,
                            onValueChange = { newValue ->
                                params = (params + (paramDef.key to newValue)).toMutableMap()
                            }
                        )
                    }
                }

                // 저장/취소 버튼
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("취소")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(params) },
                        colors = ButtonDefaults.buttonColors(containerColor = blockColor)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("저장")
                    }
                }
            }
        }
    }
}

@Composable
private fun ParamField(
    paramDef: ParamDef,
    currentValue: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = paramDef.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (paramDef.isRequired) {
                Text(" *", color = Color.Red, fontSize = 12.sp)
            }
        }
        if (paramDef.hint.isNotEmpty()) {
            Text(
                text = paramDef.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        when (paramDef.paramType) {
            ParamType.NUMBER -> NumberField(currentValue, blockColor, onValueChange)
            ParamType.PERCENT -> PercentField(currentValue, blockColor, onValueChange)
            ParamType.STRING -> StringField(currentValue, onValueChange)
            ParamType.BOOLEAN -> BooleanField(currentValue, blockColor, onValueChange)
            ParamType.CONDITION_OPERATOR -> OperatorSelector(currentValue, blockColor, onValueChange)
            ParamType.ASSET -> AssetSelector(currentValue, blockColor, onValueChange)
            ParamType.ACCOUNT -> AccountSelector(currentValue, blockColor, onValueChange)
            ParamType.EXPRESSION -> ExpressionField(currentValue, blockColor, onValueChange)
            ParamType.TIME -> TimeSelector(currentValue, blockColor, onValueChange)
        }
    }
}

@Composable
private fun NumberField(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    var text by remember {
        mutableStateOf((current as? BlockParam.NumberParam)?.value?.toString() ?: "")
    }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            text = input
            input.toDoubleOrNull()?.let { onValueChange(BlockParam.NumberParam(it)) }
        },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = blockColor,
            focusedLabelColor = blockColor
        ),
        singleLine = true,
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun PercentField(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    var value by remember {
        mutableFloatStateOf(
            (current as? BlockParam.PercentParam)?.value?.toFloat() ?: 5f
        )
    }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("0%", style = MaterialTheme.typography.labelSmall)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(blockColor.copy(alpha = 0.15f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${String.format("%.1f", value)}%",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = blockColor
                )
            }
            Text("100%", style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = {
                value = it
                onValueChange(BlockParam.PercentParam(it.toDouble()))
            },
            valueRange = 0.1f..100f,
            colors = SliderDefaults.colors(
                thumbColor = blockColor,
                activeTrackColor = blockColor
            )
        )
    }
}

@Composable
private fun StringField(
    current: BlockParam?,
    onValueChange: (BlockParam) -> Unit
) {
    var text by remember {
        mutableStateOf((current as? BlockParam.StringParam)?.value ?: "")
    }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onValueChange(BlockParam.StringParam(it)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun BooleanField(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    val value = (current as? BlockParam.BooleanParam)?.value ?: false
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(true to "예", false to "아니오").forEach { (v, label) ->
            val isSelected = value == v
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) blockColor else blockColor.copy(alpha = 0.1f))
                    .border(1.dp, blockColor, RoundedCornerShape(10.dp))
                    .clickable { onValueChange(BlockParam.BooleanParam(v)) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else blockColor,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun OperatorSelector(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    val selected = (current as? BlockParam.ConditionOperatorParam)?.operator
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ComparisonOperator.entries.forEach { op ->
            val isSelected = selected == op
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) blockColor else blockColor.copy(alpha = 0.08f))
                    .border(1.dp, blockColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { onValueChange(BlockParam.ConditionOperatorParam(op)) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = op.symbol,
                        color = if (isSelected) Color.White else blockColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = op.displayText,
                        color = if (isSelected) Color.White.copy(0.8f) else blockColor.copy(0.7f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetSelector(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    // 샘플 자산 목록 (실제로는 API에서 검색)
    val sampleAssets = listOf(
        Triple("AAPL", "Apple Inc.", AssetType.FOREIGN_STOCK),
        Triple("TSLA", "Tesla Inc.", AssetType.FOREIGN_STOCK),
        Triple("005930", "삼성전자", AssetType.DOMESTIC_STOCK),
        Triple("000660", "SK하이닉스", AssetType.DOMESTIC_STOCK),
        Triple("BTC", "Bitcoin", AssetType.CRYPTO),
        Triple("ETH", "Ethereum", AssetType.CRYPTO),
    )
    val selected = current as? BlockParam.AssetParam
    var searchQuery by remember { mutableStateOf("") }

    Column {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("자산 검색 (예: 삼성전자, AAPL)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = blockColor)
        )
        Spacer(modifier = Modifier.height(8.dp))

        val filtered = sampleAssets.filter {
            searchQuery.isEmpty() ||
            it.first.contains(searchQuery, ignoreCase = true) ||
            it.second.contains(searchQuery, ignoreCase = true)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            filtered.take(4).forEach { (id, name, type) ->
                val isSelected = selected?.assetId == id
                val typeLabel = when (type) {
                    AssetType.DOMESTIC_STOCK -> "국내 주식"
                    AssetType.FOREIGN_STOCK -> "해외 주식"
                    AssetType.CRYPTO -> "암호화폐"
                    AssetType.ETF -> "ETF"
                    AssetType.FUND -> "펀드"
                    AssetType.BOND -> "채권"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) blockColor.copy(0.15f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (isSelected) blockColor else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onValueChange(BlockParam.AssetParam(id, name, type))
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Medium)
                        Text(
                            "$id · $typeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = blockColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountSelector(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    val sampleAccounts = listOf(
        Triple("account_bank_a", "A 통장 (신한은행)", AccountType.BANK),
        Triple("account_stock_b", "B 주식계좌 (키움증권)", AccountType.STOCK_BROKERAGE),
        Triple("account_savings_c", "C 적금 (국민은행)", AccountType.SAVINGS),
    )
    val selected = current as? BlockParam.AccountParam

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        sampleAccounts.forEach { (id, name, type) ->
            val isSelected = selected?.accountId == id
            val icon = when (type) {
                AccountType.BANK -> Icons.Default.AccountBalance
                AccountType.STOCK_BROKERAGE -> Icons.Default.ShowChart
                AccountType.SAVINGS -> Icons.Default.Savings
                AccountType.CRYPTO_EXCHANGE -> Icons.Default.CurrencyBitcoin
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) blockColor.copy(0.15f) else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (isSelected) blockColor else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onValueChange(BlockParam.AccountParam(id, name, type)) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isSelected) blockColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    name,
                    modifier = Modifier.weight(1f),
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
                if (isSelected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = blockColor)
                }
            }
        }
    }
}

@Composable
private fun ExpressionField(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    var expr by remember {
        mutableStateOf((current as? BlockParam.ExpressionParam)?.expression ?: "")
    }
    val displayText = expr.ifEmpty { "" }

    Column {
        OutlinedTextField(
            value = expr,
            onValueChange = {
                expr = it
                onValueChange(BlockParam.ExpressionParam(it, it))
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("예: (현재가) * 10 + (수수료)") },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = blockColor),
            shape = RoundedCornerShape(10.dp),
            minLines = 2,
            maxLines = 4
        )
        Spacer(modifier = Modifier.height(6.dp))

        // 자주 쓰는 변수 칩
        val suggestions = listOf("현재가", "입금액", "잔고", "수수료", "수량", "환율")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            suggestions.take(4).forEach { suggestion ->
                SuggestionChip(
                    onClick = {
                        expr += "($suggestion)"
                        onValueChange(BlockParam.ExpressionParam(expr, expr))
                    },
                    label = { Text(suggestion, fontSize = 11.sp) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = blockColor.copy(alpha = 0.1f)
                    )
                )
            }
        }
    }
}

@Composable
private fun TimeSelector(
    current: BlockParam?,
    blockColor: Color,
    onValueChange: (BlockParam) -> Unit
) {
    val schedules = listOf(
        "0 9 * * 1-5" to "평일 오전 9시",
        "0 9 1 * *" to "매월 1일 오전 9시",
        "0 9 * * 1" to "매주 월요일 오전 9시",
        "0 9 1 1,7 *" to "매 반기 첫날",
        "0 9 1 1 *" to "매년 1월 1일"
    )
    val selected = current as? BlockParam.TimeParam

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        schedules.forEach { (cron, display) ->
            val isSelected = selected?.cronExpression == cron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) blockColor.copy(0.15f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (isSelected) blockColor else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onValueChange(BlockParam.TimeParam(cron, display)) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = if (isSelected) blockColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(display, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
                    Text(
                        cron,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = blockColor)
                }
            }
        }
    }
}
