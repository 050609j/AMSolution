package com.amsolution.ui.components.blocks

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amsolution.data.models.*
import com.amsolution.ui.theme.AMColors
import com.amsolution.ui.theme.blockTypeColor

/**
 * 블록 카드 컴포넌트.
 * Trigger/Condition/Action 모두 이 컴포넌트로 렌더링됩니다.
 */
@Composable
fun BlockCard(
    block: Block,
    depth: Int = 0,
    onEdit: (Block) -> Unit = {},
    onDelete: (Block) -> Unit = {},
    onAddChild: (Block) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val blockColor = blockTypeColor(block.type)
    val indentWidth = (depth * 20).dp

    Column(modifier = modifier.padding(start = indentWidth)) {
        // 연결선 표시 (depth > 0일 때)
        if (depth > 0) {
            ConnectorLine(color = blockColor)
        }

        // 블록 본체
        BlockCardContent(
            block = block,
            blockColor = blockColor,
            onEdit = { onEdit(block) },
            onDelete = { onDelete(block) },
            onAddChild = { onAddChild(block) }
        )

        // 자식 블록들
        AnimatedVisibility(visible = block.children.isNotEmpty()) {
            Column(modifier = Modifier.padding(start = 16.dp)) {
                block.children.forEach { child ->
                    BlockCard(
                        block = child,
                        depth = depth + 1,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        onAddChild = onAddChild
                    )
                }
            }
        }

        // Condition 블록의 Else-If / Else 분기
        if (block is ConditionBlock) {
            block.elseIfBranches.forEach { elseIf ->
                BlockCard(
                    block = elseIf,
                    depth = depth,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onAddChild = onAddChild
                )
            }

            if (block.elseBranch.isNotEmpty()) {
                ElseBranchSection(
                    blocks = block.elseBranch,
                    depth = depth,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    onAddChild = onAddChild
                )
            }
        }
    }
}

@Composable
private fun BlockCardContent(
    block: Block,
    blockColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddChild: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = blockColor.copy(alpha = 0.12f)
        ),
        border = BorderStroke(1.5.dp, blockColor.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 블록 타입 태그
                BlockTypeChip(blockType = block.type, color = blockColor)

                Spacer(modifier = Modifier.width(8.dp))

                // Condition 타입 태그 (if/else-if/else)
                if (block is ConditionBlock) {
                    ConditionTypeChip(conditionType = block.conditionType)
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // 블록 라벨
                Text(
                    text = block.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                // 액션 버튼
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "확장",
                        tint = blockColor
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "편집", tint = blockColor)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "삭제", tint = AMColors.ErrorColor)
                }
            }

            // 파라미터 표시
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    block.params.forEach { (key, value) ->
                        ParamRow(key = key, value = value.toDisplayString(), color = blockColor)
                    }

                    // 자식 추가 버튼
                    if (block.type != BlockType.TRIGGER || block.children.isEmpty()) {
                        AddChildButton(blockType = block.type, color = blockColor, onClick = onAddChild)
                    }
                }
            }
        }
    }
}

@Composable
fun BlockTypeChip(blockType: BlockType, color: Color) {
    val label = when (blockType) {
        BlockType.TRIGGER -> "TRIGGER"
        BlockType.CONDITION -> "IF"
        BlockType.ACTION -> "ACTION"
    }
    val icon = when (blockType) {
        BlockType.TRIGGER -> Icons.Default.PlayArrow
        BlockType.CONDITION -> Icons.Default.AccountTree
        BlockType.ACTION -> Icons.Default.FlashOn
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ConditionTypeChip(conditionType: ConditionBranchType) {
    val (label, color) = when (conditionType) {
        ConditionBranchType.IF -> "IF" to AMColors.ConditionColor
        ConditionBranchType.ELSE_IF -> "ELSE IF" to Color(0xFF9C27B0)
        ConditionBranchType.ELSE -> "ELSE" to Color(0xFF673AB7)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ParamRow(key: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$key: ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(color.copy(alpha = 0.1f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AddChildButton(blockType: BlockType, color: Color, onClick: () -> Unit) {
    val label = when (blockType) {
        BlockType.TRIGGER -> "+ 조건/액션 추가"
        BlockType.CONDITION -> "+ 액션 추가"
        BlockType.ACTION -> ""
    }
    if (label.isEmpty()) return

    TextButton(
        onClick = onClick,
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = color, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ConnectorLine(color: Color) {
    Box(
        modifier = Modifier
            .padding(start = 16.dp)
            .width(2.dp)
            .height(8.dp)
            .background(color.copy(alpha = 0.4f))
    )
}

@Composable
private fun ElseBranchSection(
    blocks: List<Block>,
    depth: Int,
    onEdit: (Block) -> Unit,
    onDelete: (Block) -> Unit,
    onAddChild: (Block) -> Unit
) {
    Column {
        // ELSE 헤더
        Row(
            modifier = Modifier
                .padding(vertical = 4.dp, horizontal = (depth * 20).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF673AB7).copy(alpha = 0.15f))
                .border(1.dp, Color(0xFF673AB7).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.AccountTree,
                contentDescription = null,
                tint = Color(0xFF673AB7),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("ELSE", color = Color(0xFF673AB7), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        blocks.forEach { child ->
            BlockCard(
                block = child,
                depth = depth + 1,
                onEdit = onEdit,
                onDelete = onDelete,
                onAddChild = onAddChild
            )
        }
    }
}
