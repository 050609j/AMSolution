package com.amsolution.ui.components.blocks

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.amsolution.data.models.*
import com.amsolution.ui.theme.AMColors

/**
 * Scratch 스타일 개별 블록 컴포넌트.
 * Canvas로 직접 퍼즐 모양을 그리고, 내부에 Compose UI를 올립니다.
 */
@Composable
fun ScratchBlock(
    block: Block,
    isSelected: Boolean = false,
    isDragging: Boolean = false,
    onSelect: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDragStart: (Offset) -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val blockColor = scratchBlockColor(block)
    val (fillColor, strokeColor) = BlockShape.colorsForType(block.type, blockColor)

    val elevation = if (isDragging) 16.dp else if (isSelected) 6.dp else 2.dp
    val scale = if (isDragging) 1.05f else 1f

    // 블록 높이 (내용에 따라)
    val headerHeightDp = 56.dp
    val childrenHeightDp = if (block is ConditionBlock && block.children.isNotEmpty())
        (block.children.size * 64).dp else 0.dp

    val headerHeightPx = with(density) { headerHeightDp.toPx() }
    val totalHeightPx = with(density) { (headerHeightDp + childrenHeightDp).toPx() }

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = RoundedCornerShape(4.dp), clip = false)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isDragging) 0.92f else 1f
            }
            .pointerInput(block.id) {
                detectDragGestures(
                    onDragStart = { offset -> onDragStart(offset) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount)
                    },
                    onDragEnd = { onDragEnd() }
                )
            }
            .pointerInput(block.id) {
                detectTapGestures(onTap = { onSelect() }, onDoubleTap = { onEdit() })
            }
    ) {
        // Canvas로 블록 외형 그리기
        var blockWidthPx by remember { mutableFloatStateOf(0f) }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeightDp + childrenHeightDp)
                .onSizeChanged { blockWidthPx = it.width.toFloat() }
        ) {
            val path = when (block) {
                is TriggerBlock -> BlockShape.triggerPath(size.width, size.height)
                is ConditionBlock -> BlockShape.conditionPath(
                    width = size.width,
                    headerHeight = headerHeightPx,
                    innerHeight = with(density) { childrenHeightDp.toPx() }
                )
                is ActionBlock -> BlockShape.actionPath(size.width, size.height)
            }

            with(BlockShape) {
                drawBlock(
                    path = path,
                    fillColor = if (isSelected) fillColor.copy(alpha = 0.9f) else fillColor,
                    strokeColor = if (isSelected) Color.White else strokeColor,
                    strokeWidth = if (isSelected) 3f else 2.5f
                )
            }

            // 드래그 중 글로우 효과
            if (isDragging) {
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.25f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f)
                )
            }
        }

        // 블록 내부 UI
        BlockContent(
            block = block,
            headerHeight = headerHeightDp,
            isSelected = isSelected,
            onEdit = onEdit,
            onDelete = onDelete
        )
    }
}

@Composable
private fun BlockContent(
    block: Block,
    headerHeight: Dp,
    isSelected: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column {
        // 헤더 영역 (블록 라벨 + 버튼)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .padding(
                    start = 12.dp,
                    end = 8.dp,
                    top = if (block is TriggerBlock) 8.dp else 14.dp,  // 홈 때문에 상단 여백 다름
                    bottom = 4.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                // 블록 타입 아이콘
                BlockTypeIcon(block = block)

                Spacer(modifier = Modifier.width(8.dp))

                // 블록 라벨
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // 파라미터 인라인 표시
                    val paramSummary = block.params.entries
                        .take(2)
                        .joinToString(" · ") { (_, v) -> v.toDisplayString() }
                    if (paramSummary.isNotEmpty()) {
                        Text(
                            text = paramSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 편집/삭제 버튼 (선택 시만 표시)
                AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Row {
                        SmallIconButton(
                            icon = Icons.Default.Edit,
                            tint = Color.White.copy(alpha = 0.9f),
                            onClick = onEdit
                        )
                        SmallIconButton(
                            icon = Icons.Default.DeleteOutline,
                            tint = Color(0xFFFFCDD2),
                            onClick = onDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockTypeIcon(block: Block) {
    val (icon, tint) = when (block) {
        is TriggerBlock -> when (block.triggerKind) {
            TriggerKind.DEPOSIT_RECEIVED -> Icons.Default.AccountBalance to Color.White
            TriggerKind.PRICE_PERCENT_DROP -> Icons.Default.TrendingDown to Color.White
            TriggerKind.PRICE_PERCENT_RISE -> Icons.Default.TrendingUp to Color.White
            TriggerKind.SCHEDULED_TIME -> Icons.Default.Schedule to Color.White
            TriggerKind.MOVING_AVERAGE_CROSS -> Icons.Default.ShowChart to Color.White
            TriggerKind.PORTFOLIO_REBALANCE -> Icons.Default.PieChart to Color.White
            TriggerKind.DIVIDEND_RECEIVED -> Icons.Default.Payments to Color.White
            else -> Icons.Default.PlayArrow to Color.White
        }
        is ConditionBlock -> when (block.conditionType) {
            ConditionBranchType.IF -> Icons.Default.QuestionMark to Color.White
            ConditionBranchType.ELSE_IF -> Icons.Default.MergeType to Color.White
            ConditionBranchType.ELSE -> Icons.Default.Loop to Color.White
        }
        is ActionBlock -> when (block.actionKind) {
            ActionKind.BUY_ASSET_MARKET, ActionKind.BUY_ASSET_LIMIT, ActionKind.BUY_ASSET_FIXED_AMOUNT ->
                Icons.Default.AddShoppingCart to Color.White
            ActionKind.SELL_ASSET_MARKET, ActionKind.SELL_ASSET_LIMIT, ActionKind.SELL_ASSET_ALL ->
                Icons.Default.RemoveShoppingCart to Color.White
            ActionKind.TRANSFER_FIXED_AMOUNT, ActionKind.TRANSFER_PERCENT_OF_DEPOSIT, ActionKind.TRANSFER_PERCENT_OF_BALANCE ->
                Icons.Default.SwapHoriz to Color.White
            ActionKind.EXCHANGE_CURRENCY -> Icons.Default.CurrencyExchange to Color.White
            ActionKind.SEND_NOTIFICATION -> Icons.Default.Notifications to Color.White
            ActionKind.LOG_ERROR -> Icons.Default.Error to Color(0xFFFFCDD2)
            else -> Icons.Default.FlashOn to Color.White
        }
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun SmallIconButton(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(28.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

/**
 * 블록 타입과 종류에 따른 Scratch 스타일 색상
 */
fun scratchBlockColor(block: Block): Color = when (block) {
    is TriggerBlock -> when (block.triggerKind) {
        TriggerKind.DEPOSIT_RECEIVED -> Color(0xFF1565C0)
        TriggerKind.WITHDRAWAL_MADE -> Color(0xFF0277BD)
        TriggerKind.PRICE_PERCENT_DROP -> Color(0xFFC62828)
        TriggerKind.PRICE_PERCENT_RISE -> Color(0xFF2E7D32)
        TriggerKind.SCHEDULED_TIME -> Color(0xFF6A1B9A)
        TriggerKind.MOVING_AVERAGE_CROSS -> Color(0xFFE65100)
        TriggerKind.PORTFOLIO_REBALANCE -> Color(0xFF00695C)
        TriggerKind.DIVIDEND_RECEIVED -> Color(0xFF00838F)
        TriggerKind.ASSET_PRICE_ABOVE -> Color(0xFF1B5E20)
        TriggerKind.ASSET_PRICE_BELOW -> Color(0xFFB71C1C)
        TriggerKind.ASSET_PRICE_CHANGE -> Color(0xFF4527A0)
        TriggerKind.MARKET_OPEN -> Color(0xFF1976D2)
        TriggerKind.MARKET_CLOSE -> Color(0xFF455A64)
    }
    is ConditionBlock -> when (block.conditionType) {
        ConditionBranchType.IF -> Color(0xFF7B1FA2)
        ConditionBranchType.ELSE_IF -> Color(0xFF9C27B0)
        ConditionBranchType.ELSE -> Color(0xFF6A1B9A)
    }
    is ActionBlock -> when (block.actionKind) {
        ActionKind.BUY_ASSET_MARKET, ActionKind.BUY_ASSET_LIMIT, ActionKind.BUY_ASSET_FIXED_AMOUNT ->
            Color(0xFF1565C0)
        ActionKind.SELL_ASSET_MARKET, ActionKind.SELL_ASSET_LIMIT, ActionKind.SELL_ASSET_ALL ->
            Color(0xFFC62828)
        ActionKind.TRANSFER_FIXED_AMOUNT, ActionKind.TRANSFER_PERCENT_OF_DEPOSIT, ActionKind.TRANSFER_PERCENT_OF_BALANCE ->
            Color(0xFF1B5E20)
        ActionKind.EXCHANGE_CURRENCY -> Color(0xFF4527A0)
        ActionKind.SEND_NOTIFICATION -> Color(0xFFBF360C)
        ActionKind.LOG_ERROR -> Color(0xFF37474F)
        ActionKind.REBALANCE_PORTFOLIO -> Color(0xFF006064)
        ActionKind.SAVE_TO_SAVINGS -> Color(0xFF00695C)
        ActionKind.CANCEL_ORDER -> Color(0xFF455A64)
    }
}
