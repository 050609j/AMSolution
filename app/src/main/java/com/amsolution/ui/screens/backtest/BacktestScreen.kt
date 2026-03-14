package com.amsolution.ui.screens.backtest

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.amsolution.data.models.BacktestResult
import com.amsolution.engine.backtest.BacktestConfig
import com.amsolution.engine.backtest.BacktestProgress
import com.amsolution.ui.theme.AMColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacktestScreen(
    algorithmId: String,
    onBack: () -> Unit,
    viewModel: BacktestViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var startDate by remember { mutableStateOf(LocalDateTime.now().minusYears(3)) }
    var endDate by remember { mutableStateOf(LocalDateTime.now()) }
    var initialCapital by remember { mutableStateOf("10000000") }
    var selectedBenchmark by remember { mutableStateOf("KOSPI") }

    LaunchedEffect(algorithmId) {
        viewModel.loadAlgorithm(algorithmId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("백테스트") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "뒤로")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 설정 카드
            item {
                BacktestConfigCard(
                    startDate = startDate,
                    endDate = endDate,
                    initialCapital = initialCapital,
                    selectedBenchmark = selectedBenchmark,
                    onStartDateChange = { startDate = it },
                    onEndDateChange = { endDate = it },
                    onCapitalChange = { initialCapital = it },
                    onBenchmarkChange = { selectedBenchmark = it },
                    onRunBacktest = {
                        viewModel.runBacktest(
                            BacktestConfig(
                                algorithm = uiState.algorithm!!,
                                startDate = startDate,
                                endDate = endDate,
                                initialCapital = initialCapital.toDoubleOrNull() ?: 10_000_000.0,
                                benchmarkIndex = selectedBenchmark
                            )
                        )
                    },
                    isRunning = uiState.isRunning,
                    algorithmLoaded = uiState.algorithm != null
                )
            }

            // 진행 상태
            if (uiState.isRunning) {
                item {
                    BacktestProgressCard(
                        message = uiState.progressMessage,
                        progress = uiState.progressPercent / 100f
                    )
                }
            }

            // 결과
            uiState.result?.let { result ->
                item { BacktestResultSummary(result = result) }
                item { BacktestReturnChart(result = result) }
                item { BacktestRiskMetrics(result = result) }
                item { BacktestTradeStats(result = result) }
            }

            uiState.errorMessage?.let { error ->
                item {
                    ErrorCard(message = error)
                }
            }
        }
    }
}

@Composable
private fun BacktestConfigCard(
    startDate: LocalDateTime,
    endDate: LocalDateTime,
    initialCapital: String,
    selectedBenchmark: String,
    onStartDateChange: (LocalDateTime) -> Unit,
    onEndDateChange: (LocalDateTime) -> Unit,
    onCapitalChange: (String) -> Unit,
    onBenchmarkChange: (String) -> Unit,
    onRunBacktest: () -> Unit,
    isRunning: Boolean,
    algorithmLoaded: Boolean
) {
    val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "백테스트 설정",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 기간 설정
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // 빠른 기간 선택 버튼
                val quickPeriods = listOf("1년" to 1, "3년" to 3, "5년" to 5)
                quickPeriods.forEach { (label, years) ->
                    FilterChip(
                        selected = startDate.year == LocalDateTime.now().minusYears(years.toLong()).year,
                        onClick = { onStartDateChange(LocalDateTime.now().minusYears(years.toLong())) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startDate.format(dateFormatter),
                    onValueChange = { /* 날짜 파서 */ },
                    label = { Text("시작일") },
                    modifier = Modifier.weight(1f),
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                )
                OutlinedTextField(
                    value = endDate.format(dateFormatter),
                    onValueChange = { /* 날짜 파서 */ },
                    label = { Text("종료일") },
                    modifier = Modifier.weight(1f),
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = initialCapital,
                onValueChange = onCapitalChange,
                label = { Text("초기 자본 (원)") },
                modifier = Modifier.fillMaxWidth(),
                prefix = { Text("₩ ") }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 벤치마크 선택
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("KOSPI", "S&P500", "NASDAQ").forEach { bench ->
                    FilterChip(
                        selected = selectedBenchmark == bench,
                        onClick = { onBenchmarkChange(bench) },
                        label = { Text(bench) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onRunBacktest,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isRunning && algorithmLoaded
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("시뮬레이션 실행 중...")
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("백테스트 시작")
                }
            }
        }
    }
}

@Composable
private fun BacktestProgressCard(message: String, progress: Float) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun BacktestResultSummary(result: BacktestResult) {
    val returnColor = if (result.totalReturnPercent >= 0) Color(0xFF2E7D32) else AMColors.ErrorColor

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "성과 요약",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            // 주요 지표 그리드
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricBox(
                    label = "총 수익률",
                    value = "${String.format("%.2f", result.totalReturnPercent)}%",
                    valueColor = returnColor,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "연 수익률",
                    value = "${String.format("%.2f", result.annualizedReturnPercent)}%",
                    valueColor = returnColor,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricBox(
                    label = "벤치마크 대비",
                    value = "${String.format("%.2f", result.totalReturnPercent - result.benchmarkReturnPercent)}%",
                    valueColor = if (result.totalReturnPercent >= result.benchmarkReturnPercent)
                        Color(0xFF2E7D32) else AMColors.ErrorColor,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "최대 낙폭(MDD)",
                    value = "-${String.format("%.2f", result.maxDrawdownPercent)}%",
                    valueColor = AMColors.ErrorColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun BacktestReturnChart(result: BacktestResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "포트폴리오 가치 변화",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            // TODO: MPAndroidChart 또는 Canvas API로 실제 차트 렌더링
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ShowChart,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${result.portfolioValueTimeSeries.size}개 데이터 포인트",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun BacktestRiskMetrics(result: BacktestResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("리스크 지표", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            RiskMetricRow("샤프 비율", String.format("%.3f", result.sharpeRatio), "1.0 이상 양호")
            RiskMetricRow("소르티노 비율", String.format("%.3f", result.sortinoRatio), "하방 리스크 조정 수익률")
            RiskMetricRow("칼마 비율", String.format("%.3f", result.calmarRatio), "MDD 대비 수익률")
            RiskMetricRow("변동성 (연율화)", "${String.format("%.2f", result.volatilityPercent)}%", "낮을수록 안정적")
            RiskMetricRow("최대 낙폭 지속", "${result.maxDrawdownDuration}일", "MDD 회복까지 기간")
        }
    }
}

@Composable
private fun RiskMetricRow(label: String, value: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun BacktestTradeStats(result: BacktestResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("거래 통계", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricBox("총 거래", "${result.totalTrades}회", modifier = Modifier.weight(1f))
                MetricBox("승률", "${String.format("%.1f", result.winRate)}%",
                    valueColor = if (result.winRate >= 50) Color(0xFF2E7D32) else AMColors.ErrorColor,
                    modifier = Modifier.weight(1f))
                MetricBox("수익 팩터", String.format("%.2f", result.profitFactor),
                    valueColor = if (result.profitFactor >= 1.5) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AMColors.ErrorColor.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Error, contentDescription = null, tint = AMColors.ErrorColor)
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, color = AMColors.ErrorColor)
        }
    }
}
