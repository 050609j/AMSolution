package com.amsolution.data.repository

import com.amsolution.data.models.Algorithm
import com.amsolution.data.models.BacktestPeriod
import com.amsolution.data.models.MarketPost

interface MarketRepository {
    suspend fun getPosts(category: String, sortByPeriod: BacktestPeriod): List<MarketPost>
    suspend fun getFeaturedTemplates(): List<MarketPost>
    suspend fun searchPosts(query: String): List<MarketPost>
    suspend fun getPostById(postId: String): MarketPost?
    suspend fun publishAlgorithm(algorithm: Algorithm, title: String, description: String, tags: List<String>): String
    suspend fun likePost(postId: String)
    suspend fun downloadAlgorithm(postId: String): Algorithm?
}
