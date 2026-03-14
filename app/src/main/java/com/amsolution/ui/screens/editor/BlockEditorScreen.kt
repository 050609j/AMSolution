package com.amsolution.ui.screens.editor

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.amsolution.data.models.*
import com.amsolution.ui.components.blocks.BlockCard
import com.amsolution.ui.components.blocks.BlockTypeChip
import com.amsolution.ui.theme.AMColors
import com.amsolution.ui.theme.blockTypeColor

/**
 * 블록 코드 에디터 화면.
 * 좌측: 블록 팔레트 (드래그 소스)
 * 우측/중앙: 블록 캔버스 (드롭 대상)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockEditorScreen(
    algorithmId: String? = null,
    onBack: () -> Unit = {},
    onBacktest: (String) -> Unit = {},
    viewModel: BlockEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showPalette by remember { mutableStateOf(false) }
    var showNLPDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var selectedPaletteTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(algorithmId) {
        algorithmId?.let { viewModel.loadAlgorithm(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.algorithmName.ifEmpty { "새 알고리즘" },
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (uiState.isDirty) {
                            Text(
                                text = "저장되지 않은 변경사항",
                                style = MaterialTheme.typography.labelSmall,
                                color = AMColors.WarningColor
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
                    // NLP 변환 버튼
                    IconButton(onClick = { showNLPDialog = true }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI 변환", tint = AMColors.ConditionColor)
                    }
                    // 저장
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Default.Save, contentDescription = "저장")
                    }
                    // 백테스트 실행
                    Button(
                        onClick = { uiState.savedAlgorithmId?.let { onBacktest(it) } },
                        enabled = uiState.rootBlock != null,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("백테스트")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPalette = !showPalette },
                containerColor = if (showPalette) AMColors.ErrorColor else MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (showPalette) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = "블록 추가"
                )
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 블록 팔레트 (왼쪽 드로어)
            AnimatedVisibility(
                visible = showPalette,
                enter = slideInHorizontally() + fadeIn(),
                exit = slideOutHorizontally() + fadeOut()
            ) {
                BlockPalette(
                    selectedTab = selectedPaletteTab,
                    onTabSelected = { selectedPaletteTab = it },
                    onBlockSelected = { template ->
                        viewModel.addBlockFromTemplate(template)
                        showPalette = false
                    },
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                )
            }

            // 블록 캔버스 (메인 영역)
            BlockCanvas(
                uiState = uiState,
                onEditBlock = viewModel::editBlock,
                onDeleteBlock = viewModel::deleteBlock,
                onAddChild = { block ->
                    showPalette = true
                    viewModel.setParentForNextBlock(block)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }

    // NLP 자연어 입력 다이얼로그
    if (showNLPDialog) {
        NLPInputDialog(
            onDismiss = { showNLPDialog = false },
            onConvert = { text ->
                viewModel.convertFromNaturalLanguage(text)
                showNLPDialog = false
            }
        )
    }

    // 저장 다이얼로그
    if (showSaveDialog) {
        SaveAlgorithmDialog(
            currentName = uiState.algorithmName,
            onDismiss = { showSaveDialog = false },
            onSave = { name, description ->
                viewModel.saveAlgorithm(name, description)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun BlockCanvas(
    uiState: BlockEditorUiState,
    onEditBlock: (Block) -> Unit,
    onDeleteBlock: (Block) -> Unit,
    onAddChild: (Block) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            uiState.nlpProcessing -> {
                NLPLoadingIndicator(
                    message = uiState.nlpMessage,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            uiState.rootBlock == null -> {
                EmptyCanvasHint(modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        BlockCard(
                            block = uiState.rootBlock,
                            depth = 0,
                            onEdit = onEditBlock,
                            onDelete = onDeleteBlock,
                            onAddChild = onAddChild
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockPalette(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBlockSelected: (BlockTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        "트리거" to BlockType.TRIGGER,
        "조건" to BlockType.CONDITION,
        "액션" to BlockType.ACTION
    )

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 4.dp
    ) {
        Column {
            // 탭
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                tabs.forEachIndexed { index, (label, type) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { onTabSelected(index) },
                        text = {
                            Text(
                                label,
                                color = if (selectedTab == index) blockTypeColor(type)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = MaterialTheme.typography.labelSmall.fontSize
                            )
                        }
                    )
                }
            }

            // 블록 목록
            val templates = when (selectedTab) {
                0 -> BlockCatalog.ALL_TRIGGERS
                1 -> BlockCatalog.ALL_CONDITIONS
                else -> BlockCatalog.ALL_ACTIONS
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(templates) { template ->
                    PaletteBlockItem(
                        template = template,
                        onClick = { onBlockSelected(template) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteBlockItem(
    template: BlockTemplate,
    onClick: () -> Unit
) {
    val color = Color(template.color)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 타입 뱃지
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = template.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                Icons.Default.Add,
                contentDescription = "추가",
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptyCanvasHint(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.Widgets,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "알고리즘을 시작하세요",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "+ 버튼을 눌러 트리거 블록을 추가하거나\nAI 버튼으로 자연어를 블록으로 변환하세요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun NLPLoadingIndicator(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = AMColors.ConditionColor)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NLPInputDialog(
    onDismiss: () -> Unit,
    onConvert: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AMColors.ConditionColor) },
        title = { Text("AI 자연어 변환") },
        text = {
            Column {
                Text(
                    text = "자산 관리 전략을 자연어로 설명하면 AI가 블록 코드로 변환합니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    placeholder = {
                        Text(
                            "예: B 주식이 10% 떨어질 때마다 10주 추가 매수하되,\n주식 계좌에 돈이 없으면 A 통장에서 가져와",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    maxLines = 8
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConvert(text) },
                enabled = text.isNotBlank()
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("변환")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun SaveAlgorithmDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("알고리즘 저장") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("이름") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("설명 (선택)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, description) }) { Text("저장") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

// BlockTemplate에 대한 타입 별칭 (편의용)
typealias BlockTemplate = com.amsolution.data.models.BlockTemplate
