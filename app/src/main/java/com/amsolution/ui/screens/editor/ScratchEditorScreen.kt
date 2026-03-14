package com.amsolution.ui.screens.editor

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.amsolution.data.models.*
import com.amsolution.ui.components.blocks.*
import com.amsolution.ui.theme.AMColors
import com.amsolution.ui.theme.blockTypeColor

/**
 * Scratch 스타일 블록 에디터 화면.
 *
 * 레이아웃:
 * ┌─────────────┬──────────────────────────────┐
 * │  TOOLBOX    │                              │
 * │  (팔레트)   │       CANVAS (캔버스)         │
 * │  - TRIGGER  │    퍼즐 모양 블록들이         │
 * │  - IF/ELIF  │    수직으로 쌓임              │
 * │  - ACTION   │                              │
 * │  260dp      │                              │
 * └─────────────┴──────────────────────────────┘
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScratchEditorScreen(
    algorithmId: String? = null,
    onBack: () -> Unit = {},
    onBacktest: (String) -> Unit = {},
    viewModel: BlockEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // 드래그 상태
    var selectedBlockId by remember { mutableStateOf<String?>(null) }
    var draggingBlockId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var snapTargetId by remember { mutableStateOf<String?>(null) }

    // 팔레트 선택 상태
    var paletteTab by remember { mutableIntStateOf(0) }
    var showNLPDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    // 편집 다이얼로그
    var editingBlock by remember { mutableStateOf<Block?>(null) }

    LaunchedEffect(algorithmId) {
        algorithmId?.let { viewModel.loadAlgorithm(it) }
    }

    Scaffold(
        topBar = {
            EditorTopBar(
                algorithmName = uiState.algorithmName,
                isDirty = uiState.isDirty,
                hasAlgorithm = uiState.rootBlock != null,
                onBack = onBack,
                onNLP = { showNLPDialog = true },
                onSave = { showSaveDialog = true },
                onBacktest = { uiState.savedAlgorithmId?.let { onBacktest(it) } },
                onUndo = { /* TODO */ },
                onRedo = { /* TODO */ }
            )
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── 왼쪽: 블록 팔레트 (Scratch Toolbox) ──
            ScratchToolbox(
                selectedTab = paletteTab,
                onTabSelected = { paletteTab = it },
                onBlockDragToCanvas = { template ->
                    viewModel.addBlockFromTemplate(template)
                },
                modifier = Modifier
                    .width(268.dp)
                    .fillMaxHeight()
            )

            // 구분선
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            )

            // ── 오른쪽: 캔버스 ──
            ScratchCanvas(
                uiState = uiState,
                selectedBlockId = selectedBlockId,
                draggingBlockId = draggingBlockId,
                snapTargetId = snapTargetId,
                onBlockSelect = { block -> selectedBlockId = block.id },
                onBlockEdit = { block -> editingBlock = block },
                onBlockDelete = { block ->
                    viewModel.deleteBlock(block)
                    if (selectedBlockId == block.id) selectedBlockId = null
                },
                onDragStart = { block, offset ->
                    draggingBlockId = block.id
                    dragOffset = offset
                },
                onDrag = { delta -> dragOffset += delta },
                onDragEnd = {
                    draggingBlockId = null
                    dragOffset = Offset.Zero
                    snapTargetId = null
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { selectedBlockId = null })
                    }
            )
        }
    }

    // 블록 파라미터 편집 다이얼로그
    editingBlock?.let { block ->
        val template = findTemplate(block)
        BlockParamEditorDialog(
            block = block,
            template = template,
            onDismiss = { editingBlock = null },
            onSave = { updatedParams ->
                viewModel.updateBlockParams(block, updatedParams)
                editingBlock = null
            }
        )
    }

    // NLP 다이얼로그
    if (showNLPDialog) {
        NLPEditorDialog(
            onDismiss = { showNLPDialog = false },
            onConvert = { text ->
                viewModel.convertFromNaturalLanguage(text)
                showNLPDialog = false
            },
            isProcessing = uiState.nlpProcessing,
            processingMessage = uiState.nlpMessage
        )
    }

    // 저장 다이얼로그
    if (showSaveDialog) {
        SaveDialog(
            currentName = uiState.algorithmName,
            onDismiss = { showSaveDialog = false },
            onSave = { name, desc ->
                viewModel.saveAlgorithm(name, desc)
                showSaveDialog = false
            }
        )
    }
}

// ──────────────────────────────────────────────
//  TOP BAR
// ──────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTopBar(
    algorithmName: String,
    isDirty: Boolean,
    hasAlgorithm: Boolean,
    onBack: () -> Unit,
    onNLP: () -> Unit,
    onSave: () -> Unit,
    onBacktest: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = algorithmName.ifEmpty { "새 알고리즘" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (isDirty) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(AMColors.WarningColor)
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "뒤로")
            }
        },
        actions = {
            // 실행 취소/다시 실행
            IconButton(onClick = onUndo) {
                Icon(Icons.Default.Undo, contentDescription = "실행 취소", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRedo) {
                Icon(Icons.Default.Redo, contentDescription = "다시 실행", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // AI 변환
            IconButton(onClick = onNLP) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "AI 변환", tint = AMColors.ConditionColor)
            }

            // 저장
            IconButton(onClick = onSave) {
                Icon(Icons.Default.Save, contentDescription = "저장")
            }

            // 백테스트
            Button(
                onClick = onBacktest,
                enabled = hasAlgorithm,
                modifier = Modifier.padding(end = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AMColors.ActionColor)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("백테스트")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

// ──────────────────────────────────────────────
//  TOOLBOX (왼쪽 팔레트)
// ──────────────────────────────────────────────

@Composable
private fun ScratchToolbox(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBlockDragToCanvas: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf(
        ToolboxCategory("트리거", AMColors.TriggerColor, BlockCatalog.ALL_TRIGGERS),
        ToolboxCategory("조건", AMColors.ConditionColor, BlockCatalog.ALL_CONDITIONS),
        ToolboxCategory("액션", AMColors.ActionColor, BlockCatalog.ALL_ACTIONS)
    )

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 4.dp
    ) {
        Column {
            // 카테고리 탭 (세로 탭)
            Row(modifier = Modifier.fillMaxWidth()) {
                categories.forEachIndexed { i, cat ->
                    val isSelected = selectedTab == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (isSelected) cat.color else Color.Transparent)
                            .clickable { onTabSelected(i) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else cat.color
                        )
                    }
                }
            }

            HorizontalDivider(color = categories[selectedTab].color.copy(alpha = 0.3f))

            // 블록 목록
            val currentCategory = categories[selectedTab]
            LazyColumn(
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "${currentCategory.name} 블록",
                        style = MaterialTheme.typography.labelSmall,
                        color = currentCategory.color,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                items(currentCategory.templates) { template ->
                    ToolboxBlockItem(
                        template = template,
                        categoryColor = currentCategory.color,
                        onClick = { onBlockDragToCanvas(template) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolboxBlockItem(
    template: BlockTemplate,
    categoryColor: Color,
    onClick: () -> Unit
) {
    val color = Color(template.color)

    // 미니 퍼즐 블록 프리뷰
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.5.dp, color.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 블록 색상 사이드바
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Icon(
                Icons.Default.AddCircleOutline,
                contentDescription = "추가",
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

data class ToolboxCategory(
    val name: String,
    val color: Color,
    val templates: List<BlockTemplate>
)

// ──────────────────────────────────────────────
//  CANVAS (오른쪽 편집 영역)
// ──────────────────────────────────────────────

@Composable
private fun ScratchCanvas(
    uiState: BlockEditorUiState,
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
    Box(
        modifier = modifier.background(
            color = MaterialTheme.colorScheme.background
        )
    ) {
        // 격자 패턴 배경 (Scratch 스타일)
        GridBackground(modifier = Modifier.fillMaxSize())

        when {
            uiState.isLoading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            uiState.nlpProcessing -> {
                NLPProgressCard(
                    message = uiState.nlpMessage,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            uiState.rootBlock == null -> {
                EmptyCanvasGuide(modifier = Modifier.align(Alignment.Center))
            }

            else -> {
                // 메인 블록 스택 (스크롤 가능)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    BlockStack(
                        rootBlock = uiState.rootBlock,
                        selectedBlockId = selectedBlockId,
                        draggingBlockId = draggingBlockId,
                        snapTargetId = snapTargetId,
                        onBlockSelect = onBlockSelect,
                        onBlockEdit = onBlockEdit,
                        onBlockDelete = onBlockDelete,
                        onDragStart = onDragStart,
                        onDrag = onDrag,
                        onDragEnd = onDragEnd,
                        modifier = Modifier.width(380.dp)
                    )
                }
            }
        }

        // 우측 하단: 줌 컨트롤
        ZoomControls(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

@Composable
private fun GridBackground(modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f)
    Canvas(modifier = modifier) {
        val gridSize = 28f
        var x = 0f
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += gridSize
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += gridSize
        }
    }
}

@Composable
private fun ZoomControls(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SmallControlButton(icon = Icons.Default.Add, onClick = { /* 줌 인 */ })
        SmallControlButton(icon = Icons.Default.Remove, onClick = { /* 줌 아웃 */ })
        SmallControlButton(icon = Icons.Default.FitScreen, onClick = { /* 전체 보기 */ })
    }
}

@Composable
private fun SmallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EmptyCanvasGuide(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Scratch 스타일 안내 일러스트
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Widgets,
                contentDescription = null,
                modifier = Modifier.size(60.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "블록을 조립해 전략을 만드세요",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 단계별 가이드
        val steps = listOf(
            Icons.Default.PlayArrow to "왼쪽 팔레트에서 트리거 블록을 선택",
            Icons.Default.AccountTree to "조건 블록으로 상황을 판단",
            Icons.Default.FlashOn to "액션 블록으로 실행할 작업 설정",
            Icons.Default.AutoAwesome to "또는 AI 버튼으로 자동 생성"
        )
        steps.forEach { (icon, text) ->
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NLPProgressCard(message: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.padding(32.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = AMColors.ConditionColor)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "AI가 분석 중",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ──────────────────────────────────────────────
//  DIALOGS
// ──────────────────────────────────────────────

@Composable
private fun NLPEditorDialog(
    onDismiss: () -> Unit,
    onConvert: (String) -> Unit,
    isProcessing: Boolean,
    processingMessage: String
) {
    var text by remember { mutableStateOf("") }
    val exampleTexts = listOf(
        "B 주식이 10% 떨어질 때마다 10주 추가 매수하고, 주식 계좌에 돈이 없으면 A 통장에서 가져와",
        "매월 급여일(25일)에 입금액의 50%를 생활비 통장으로, 30%를 주식 계좌로 자동 이체",
        "삼성전자가 200일 이동평균선 아래로 내려가면 보유 주식 전량 매도 후 알림"
    )

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        icon = {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = AMColors.ConditionColor,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text("AI 자연어 → 블록 변환", fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    "자산 관리 전략을 자연어로 설명하면 블록 코드로 자동 변환합니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    placeholder = { Text("전략을 설명해주세요...") },
                    enabled = !isProcessing,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "예시 클릭해서 사용:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                exampleTexts.forEach { example ->
                    Text(
                        text = "\"${example.take(40)}...\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = AMColors.ConditionColor,
                        modifier = Modifier
                            .clickable { text = example }
                            .padding(vertical = 3.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank() && !isProcessing) onConvert(text) },
                enabled = text.isNotBlank() && !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = AMColors.ConditionColor)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(processingMessage.take(12))
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("블록으로 변환")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("취소") }
        }
    )
}

@Composable
private fun SaveDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("알고리즘 저장", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("이름") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("설명 (선택)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, description) }) {
                Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("저장")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } }
    )
}

// ──────────────────────────────────────────────
//  HELPERS
// ──────────────────────────────────────────────

private fun findTemplate(block: Block): BlockTemplate? {
    val all = BlockCatalog.ALL_TRIGGERS + BlockCatalog.ALL_CONDITIONS + BlockCatalog.ALL_ACTIONS
    return when (block) {
        is TriggerBlock -> all.find { it.triggerKind == block.triggerKind }
        is ConditionBlock -> all.find { it.conditionKind == block.conditionKind }
        is ActionBlock -> all.find { it.actionKind == block.actionKind }
    }
}

// ──────────────────────────────────────────────
//  CANVAS EXTENSION FOR DRAWING
// ──────────────────────────────────────────────

@Composable
private fun Canvas(modifier: Modifier, onDraw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    androidx.compose.foundation.Canvas(modifier = modifier, onDraw = onDraw)
}
