package com.amsolution.ui.screens.market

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
import com.amsolution.data.models.BacktestPeriod
import com.amsolution.data.models.MarketPost
import com.amsolution.ui.theme.AMColors

/**
 * 코드 마켓 커뮤니티 화면.
 * 사용자들이 자신의 자산 관리 알고리즘을 공유하고 검색할 수 있는 공간.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    onPostClick: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: MarketViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("코드 마켓") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "새로고침")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 검색바
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearch = { viewModel.search(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // 정렬 필터 (기간별 수익률)
            PeriodFilterRow(
                selectedPeriod = uiState.selectedPeriod,
                onPeriodSelected = viewModel::selectPeriod
            )

            // 카테고리 탭
            CategoryTabRow(
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = viewModel::selectCategory
            )

            // 게시글 목록
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.posts.isEmpty() -> {
                    EmptyMarketHint(modifier = Modifier.fillMaxSize())
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 추천 템플릿 섹션
                        if (uiState.selectedCategory == MarketCategory.ALL && searchQuery.isEmpty()) {
                            item {
                                FeaturedTemplatesSection(
                                    templates = uiState.featuredTemplates,
                                    onTemplateClick = onPostClick
                                )
                            }
                        }

                        // 게시글 목록
                        items(uiState.posts, key = { it.id }) { post ->
                            MarketPostCard(
                                post = post,
                                selectedPeriod = uiState.selectedPeriod,
                                onClick = { onPostClick(post.id) },
                                onLike = { viewModel.likePost(post.id) },
                                onDownload = { viewModel.downloadPost(post.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("전략 검색...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange(""); onSearch("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "지우기")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun PeriodFilterRow(
    selectedPeriod: BacktestPeriod,
    onPeriodSelected: (BacktestPeriod) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "수익률 기준 정렬",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BacktestPeriod.entries) { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { onPeriodSelected(period) },
                    label = { Text(period.displayName) }
                )
            }
        }
    }
}

@Composable
private fun CategoryTabRow(
    selectedCategory: MarketCategory,
    onCategorySelected: (MarketCategory) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = MarketCategory.entries.indexOf(selectedCategory),
        modifier = Modifier.padding(vertical = 4.dp),
        edgePadding = 16.dp
    ) {
        MarketCategory.entries.forEachIndexed { index, category ->
            Tab(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                text = { Text(category.displayName) }
            )
        }
    }
}

@Composable
private fun FeaturedTemplatesSection(
    templates: List<MarketPost>,
    onTemplateClick: (String) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFC107), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("기본 제공 전략 템플릿", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(templates) { template ->
                FeaturedTemplateCard(template = template, onClick = { onTemplateClick(template.id) })
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "커뮤니티 전략",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeaturedTemplateCard(template: MarketPost, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(200.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                Icons.Default.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = template.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = template.detailDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun MarketPostCard(
    post: MarketPost,
    selectedPeriod: BacktestPeriod,
    onClick: () -> Unit,
    onLike: () -> Unit,
    onDownload: () -> Unit
) {
    val returnForPeriod = post.verifiedReturns[selectedPeriod] ?: 0.0
    val returnColor = if (returnForPeriod >= 0) Color(0xFF2E7D32) else AMColors.ErrorColor

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "by ${post.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 선택된 기간 수익률
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${selectedPeriod.displayName} 수익률",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${if (returnForPeriod >= 0) "+" else ""}${String.format("%.2f", returnForPeriod)}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = returnColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 설명
            Text(
                text = post.detailDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 리스크 지표 미리보기
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RiskChip(
                    label = "MDD",
                    value = "-${String.format("%.1f", post.verifiedMaxDrawdown)}%",
                    color = AMColors.ErrorColor
                )
                RiskChip(
                    label = "샤프",
                    value = String.format("%.2f", post.verifiedSharpeRatio),
                    color = AMColors.TriggerColor
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 태그
            if (post.tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(post.tags) { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("#$tag", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 액션 버튼
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onLike) {
                    Icon(Icons.Default.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${post.likes}")
                }
                TextButton(onClick = onDownload) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${post.downloads}")
                }
            }
        }
    }
}

@Composable
private fun RiskChip(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Spacer(modifier = Modifier.width(4.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun EmptyMarketHint(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Store,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("아직 공유된 전략이 없습니다", style = MaterialTheme.typography.titleMedium)
        }
    }
}

enum class MarketCategory(val displayName: String) {
    ALL("전체"),
    STOCK("주식"),
    ETF("ETF"),
    CRYPTO("코인"),
    SAVINGS("저축"),
    REBALANCING("리밸런싱"),
    DCA("분할매수")
}
