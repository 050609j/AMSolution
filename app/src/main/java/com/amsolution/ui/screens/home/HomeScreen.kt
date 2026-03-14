package com.amsolution.ui.screens.home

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
import com.amsolution.data.models.Algorithm
import com.amsolution.data.models.ExecutionStatus
import com.amsolution.ui.theme.AMColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCreateNew: () -> Unit,
    onEditAlgorithm: (String) -> Unit,
    onBacktest: (String) -> Unit,
    onMarket: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AM Solution", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onMarket) {
                        Icon(Icons.Default.Store, contentDescription = "마켓")
                    }
                    IconButton(onClick = { /* 설정 */ }) {
                        Icon(Icons.Default.Settings, contentDescription = "설정")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("새 알고리즘") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 포트폴리오 요약
            item {
                PortfolioSummaryCard(
                    totalAsset = uiState.totalAssetValue,
                    dailyChange = uiState.dailyChangePercent
                )
            }

            // 실행 중인 알고리즘
            if (uiState.activeAlgorithms.isNotEmpty()) {
                item {
                    Text(
                        "실행 중인 알고리즘",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(uiState.activeAlgorithms) { algorithm ->
                    AlgorithmCard(
                        algorithm = algorithm,
                        isActive = true,
                        onEdit = { onEditAlgorithm(algorithm.id) },
                        onBacktest = { onBacktest(algorithm.id) },
                        onToggle = { viewModel.toggleAlgorithm(algorithm.id, false) }
                    )
                }
            }

            // 내 알고리즘
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("내 알고리즘", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${uiState.myAlgorithms.size}개",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.myAlgorithms.isEmpty()) {
                item {
                    EmptyAlgorithmCard(onClick = onCreateNew)
                }
            } else {
                items(uiState.myAlgorithms) { algorithm ->
                    AlgorithmCard(
                        algorithm = algorithm,
                        isActive = false,
                        onEdit = { onEditAlgorithm(algorithm.id) },
                        onBacktest = { onBacktest(algorithm.id) },
                        onToggle = { viewModel.toggleAlgorithm(algorithm.id, true) }
                    )
                }
            }

            // 최근 실행 로그
            if (uiState.recentLogs.isNotEmpty()) {
                item {
                    Text("최근 실행 내역", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(uiState.recentLogs.take(5)) { log ->
                    LogItem(log = log)
                }
            }
        }
    }
}

@Composable
private fun PortfolioSummaryCard(totalAsset: Double, dailyChange: Double) {
    val changeColor = if (dailyChange >= 0) Color(0xFF2E7D32) else AMColors.ErrorColor
    val changePrefix = if (dailyChange >= 0) "+" else ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("총 자산", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "₩${String.format("%,.0f", totalAsset)}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$changePrefix${String.format("%.2f", dailyChange)}% (오늘)",
                style = MaterialTheme.typography.bodyMedium,
                color = changeColor,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AlgorithmCard(
    algorithm: Algorithm,
    isActive: Boolean,
    onEdit: () -> Unit,
    onBacktest: () -> Unit,
    onToggle: () -> Unit
) {
    val returnColor = algorithm.backtestSummary?.let {
        if (it.totalReturnPercent >= 0) Color(0xFF2E7D32) else AMColors.ErrorColor
    } ?: MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(AMColors.ActionColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = algorithm.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (algorithm.description.isNotEmpty()) {
                        Text(
                            text = algorithm.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 활성화 토글
                Switch(checked = isActive, onCheckedChange = { onToggle() })
            }

            // 백테스트 결과 (있으면)
            algorithm.backtestSummary?.let { summary ->
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MiniMetric("총 수익률", "${String.format("%.1f", summary.totalReturnPercent)}%", returnColor)
                    MiniMetric("MDD", "-${String.format("%.1f", summary.maxDrawdownPercent)}%", AMColors.ErrorColor)
                    MiniMetric("샤프", String.format("%.2f", summary.sharpeRatio))
                    MiniMetric("승률", "${String.format("%.0f", summary.winRate)}%")
                }
            }

            // 액션 버튼
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onBacktest) {
                    Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("백테스트")
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("편집")
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun EmptyAlgorithmCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("첫 번째 알고리즘 만들기", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun LogItem(log: com.amsolution.data.models.ExecutionLog) {
    val statusColor = when (log.status) {
        ExecutionStatus.SUCCESS -> AMColors.ActionColor
        ExecutionStatus.FAILED -> AMColors.ErrorColor
        ExecutionStatus.PARTIAL_SUCCESS -> AMColors.WarningColor
        ExecutionStatus.RUNNING -> AMColors.TriggerColor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(statusColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(log.algorithmName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(log.triggerDescription, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = log.triggeredAt.toLocalDate().toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
