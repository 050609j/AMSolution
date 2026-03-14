package com.amsolution.ui.components.blocks

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amsolution.data.models.*

/**
 * 블록 스택 - Scratch처럼 블록들이 수직으로 쌓이는 구조.
 * 블록 사이 연결선을 그리고, 들여쓰기로 계층 구조를 표현합니다.
 */
@Composable
fun BlockStack(
    rootBlock: TriggerBlock,
    selectedBlockId: String?,
    draggingBlockId: String?,
    snapTargetId: String?,
    onBlockSelect: (Block) -> Unit,
    onBlockEdit: (Block) -> Unit,
    onBlockDelete: (Block) -> Unit,
    onDragStart: (Block, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        RenderBlock(
            block = rootBlock,
            depth = 0,
            selectedBlockId = selectedBlockId,
            draggingBlockId = draggingBlockId,
            snapTargetId = snapTargetId,
            onBlockSelect = onBlockSelect,
            onBlockEdit = onBlockEdit,
            onBlockDelete = onBlockDelete,
            onDragStart = onDragStart,
            onDrag = onDrag,
            onDragEnd = onDragEnd
        )
    }
}

@Composable
private fun RenderBlock(
    block: Block,
    depth: Int,
    selectedBlockId: String?,
    draggingBlockId: String?,
    snapTargetId: String?,
    onBlockSelect: (Block) -> Unit,
    onBlockEdit: (Block) -> Unit,
    onBlockDelete: (Block) -> Unit,
    onDragStart: (Block, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val indentDp = (depth * 32).dp
    val isSelected = selectedBlockId == block.id
    val isDragging = draggingBlockId == block.id
    val isSnapTarget = snapTargetId == block.id

    Column {
        // 스냅 타겟 표시 (드래그 중 연결 위치 강조)
        AnimatedVisibility(
            visible = isSnapTarget,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            SnapIndicatorLine(
                color = scratchBlockColor(block),
                indent = indentDp
            )
        }

        Row(modifier = Modifier.padding(start = indentDp)) {
            // 깊이 > 0이면 연결선 그리기
            if (depth > 0) {
                VerticalConnectorLine(
                    color = parentColorForDepth(depth),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                // 메인 블록 (퍼즐 모양)
                ScratchBlock(
                    block = block,
                    isSelected = isSelected,
                    isDragging = isDragging,
                    onSelect = { onBlockSelect(block) },
                    onEdit = { onBlockEdit(block) },
                    onDelete = { onBlockDelete(block) },
                    onDragStart = { offset -> onDragStart(block, offset) },
                    onDrag = onDrag,
                    onDragEnd = onDragEnd,
                    modifier = Modifier.fillMaxWidth()
                )

                // 자식 블록들 (들여쓰기)
                if (block.children.isNotEmpty()) {
                    ChildBlocksArea(
                        children = block.children,
                        depth = depth,
                        blockColor = scratchBlockColor(block),
                        selectedBlockId = selectedBlockId,
                        draggingBlockId = draggingBlockId,
                        snapTargetId = snapTargetId,
                        onBlockSelect = onBlockSelect,
                        onBlockEdit = onBlockEdit,
                        onBlockDelete = onBlockDelete,
                        onDragStart = onDragStart,
                        onDrag = onDrag,
                        onDragEnd = onDragEnd
                    )
                }

                // Condition 블록의 Else-If / Else 분기
                if (block is ConditionBlock) {
                    block.elseIfBranches.forEach { elseIf ->
                        RenderBlock(
                            block = elseIf,
                            depth = depth,
                            selectedBlockId = selectedBlockId,
                            draggingBlockId = draggingBlockId,
                            snapTargetId = snapTargetId,
                            onBlockSelect = onBlockSelect,
                            onBlockEdit = onBlockEdit,
                            onBlockDelete = onBlockDelete,
                            onDragStart = onDragStart,
                            onDrag = onDrag,
                            onDragEnd = onDragEnd
                        )
                    }

                    if (block.elseBranch.isNotEmpty()) {
                        ElseBranchBlock(
                            children = block.elseBranch,
                            depth = depth,
                            selectedBlockId = selectedBlockId,
                            draggingBlockId = draggingBlockId,
                            snapTargetId = snapTargetId,
                            onBlockSelect = onBlockSelect,
                            onBlockEdit = onBlockEdit,
                            onBlockDelete = onBlockDelete,
                            onDragStart = onDragStart,
                            onDrag = onDrag,
                            onDragEnd = onDragEnd
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildBlocksArea(
    children: List<Block>,
    depth: Int,
    blockColor: Color,
    selectedBlockId: String?,
    draggingBlockId: String?,
    snapTargetId: String?,
    onBlockSelect: (Block) -> Unit,
    onBlockEdit: (Block) -> Unit,
    onBlockDelete: (Block) -> Unit,
    onDragStart: (Block, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    // 자식 영역 왼쪽에 색상 바
    Row(
        modifier = Modifier
            .padding(start = 20.dp)
    ) {
        // 왼쪽 세로 색상 바 (Scratch 스타일)
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    color = blockColor.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(2.dp)
                )
        )

        Column(modifier = Modifier.padding(start = 4.dp)) {
            children.forEach { child ->
                RenderBlock(
                    block = child,
                    depth = depth + 1,
                    selectedBlockId = selectedBlockId,
                    draggingBlockId = draggingBlockId,
                    snapTargetId = snapTargetId,
                    onBlockSelect = onBlockSelect,
                    onBlockEdit = onBlockEdit,
                    onBlockDelete = onBlockDelete,
                    onDragStart = onDragStart,
                    onDrag = onDrag,
                    onDragEnd = onDragEnd
                )
            }

            // "블록 추가" 힌트 슬롯
            EmptyBlockSlot(depth = depth + 1)
        }
    }
}

@Composable
private fun ElseBranchBlock(
    children: List<Block>,
    depth: Int,
    selectedBlockId: String?,
    draggingBlockId: String?,
    snapTargetId: String?,
    onBlockSelect: (Block) -> Unit,
    onBlockEdit: (Block) -> Unit,
    onBlockDelete: (Block) -> Unit,
    onDragStart: (Block, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val elseColor = Color(0xFF673AB7)

    Row(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .background(elseColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .background(elseColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "ELSE",
            color = elseColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp
        )
    }

    children.forEach { child ->
        RenderBlock(
            block = child,
            depth = depth + 1,
            selectedBlockId = selectedBlockId,
            draggingBlockId = draggingBlockId,
            snapTargetId = snapTargetId,
            onBlockSelect = onBlockSelect,
            onBlockEdit = onBlockEdit,
            onBlockDelete = onBlockDelete,
            onDragStart = onDragStart,
            onDrag = onDrag,
            onDragEnd = onDragEnd
        )
    }
}

@Composable
private fun EmptyBlockSlot(depth: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(vertical = 4.dp)
            .drawBehind {
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.2f),
                    style = Stroke(
                        width = 2f,
                        pathEffect = dashEffect
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+ 블록을 여기에 놓으세요",
            color = Color.White.copy(alpha = 0.35f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun VerticalConnectorLine(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(color.copy(alpha = 0.3f))
    )
}

@Composable
private fun SnapIndicatorLine(color: Color, indent: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .padding(start = indent)
            .background(
                color = color.copy(alpha = 0.7f),
                shape = RoundedCornerShape(3.dp)
            )
    )
}

private fun parentColorForDepth(depth: Int): Color {
    val colors = listOf(
        Color(0xFF1976D2),
        Color(0xFF7B1FA2),
        Color(0xFF388E3C),
        Color(0xFFE65100),
    )
    return colors[depth % colors.size]
}
