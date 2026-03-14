package com.amsolution.ui.screens.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amsolution.data.models.BacktestPeriod
import com.amsolution.data.models.MarketPost
import com.amsolution.data.repository.MarketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MarketViewModel @Inject constructor(
    private val marketRepository: MarketRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarketUiState())
    val uiState: StateFlow<MarketUiState> = _uiState.asStateFlow()

    init {
        loadPosts()
    }

    private fun loadPosts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val posts = marketRepository.getPosts(
                    category = _uiState.value.selectedCategory.name,
                    sortByPeriod = _uiState.value.selectedPeriod
                )
                val templates = marketRepository.getFeaturedTemplates()
                _uiState.update {
                    it.copy(isLoading = false, posts = posts, featuredTemplates = templates)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun selectPeriod(period: BacktestPeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
        loadPosts()
    }

    fun selectCategory(category: MarketCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadPosts()
    }

    fun search(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                loadPosts()
                return@launch
            }
            _uiState.update { it.copy(isLoading = true) }
            val results = marketRepository.searchPosts(query)
            _uiState.update { it.copy(isLoading = false, posts = results) }
        }
    }

    fun likePost(postId: String) {
        viewModelScope.launch {
            marketRepository.likePost(postId)
            _uiState.update { state ->
                state.copy(posts = state.posts.map { post ->
                    if (post.id == postId) post.copy(likes = post.likes + 1) else post
                })
            }
        }
    }

    fun downloadPost(postId: String) {
        viewModelScope.launch {
            val algorithm = marketRepository.downloadAlgorithm(postId)
            // 다운로드 후 알고리즘 저장 처리
            _uiState.update { state ->
                state.copy(posts = state.posts.map { post ->
                    if (post.id == postId) post.copy(downloads = post.downloads + 1) else post
                })
            }
        }
    }

    fun refresh() = loadPosts()
}

data class MarketUiState(
    val isLoading: Boolean = false,
    val posts: List<MarketPost> = emptyList(),
    val featuredTemplates: List<MarketPost> = emptyList(),
    val selectedPeriod: BacktestPeriod = BacktestPeriod.ONE_YEAR,
    val selectedCategory: MarketCategory = MarketCategory.ALL,
    val errorMessage: String? = null
)
