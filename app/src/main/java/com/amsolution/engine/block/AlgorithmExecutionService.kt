package com.amsolution.engine.block

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.amsolution.data.repository.AlgorithmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * 백그라운드에서 알고리즘을 실시간으로 감시하고 실행하는 Foreground Service.
 * 활성화된 알고리즘의 트리거 조건을 주기적으로 폴링하고,
 * 조건 충족 시 BlockEngine을 통해 실행합니다.
 */
@AndroidEntryPoint
class AlgorithmExecutionService : Service() {

    @Inject
    lateinit var blockEngine: BlockEngine

    @Inject
    lateinit var algorithmRepository: AlgorithmRepository

    @Inject
    lateinit var financeDataProvider: FinanceDataProvider

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val channelId = "algorithm_execution"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("알고리즘 모니터링 중..."))
        startMonitoring()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun startMonitoring() {
        serviceScope.launch {
            while (isActive) {
                monitorAlgorithms()
                delay(POLLING_INTERVAL_MS)
            }
        }
    }

    private suspend fun monitorAlgorithms() {
        val activeAlgorithms = algorithmRepository.getAllAlgorithms()
            .filter { it.isActive }

        if (activeAlgorithms.isEmpty()) return

        // 현재 시장 가격 데이터 조회
        val currentTime = LocalDateTime.now()

        for (algorithm in activeAlgorithms) {
            try {
                // 가격 변동 이벤트 생성 (실제로는 WebSocket 또는 푸시 기반)
                val priceEvent = generatePriceEventIfNeeded(algorithm)
                if (priceEvent != null) {
                    blockEngine.execute(algorithm, priceEvent)
                }

                // 정기 실행 트리거 체크
                val scheduledEvent = checkScheduledTrigger(algorithm, currentTime)
                if (scheduledEvent != null) {
                    blockEngine.execute(algorithm, scheduledEvent)
                }
            } catch (e: Exception) {
                // 개별 알고리즘 오류가 전체 서비스를 중단시키지 않도록
                e.printStackTrace()
            }
        }
    }

    private suspend fun generatePriceEventIfNeeded(
        algorithm: com.amsolution.data.models.Algorithm
    ): TriggerEvent? {
        // 트리거가 가격 관련인 경우 현재 가격 조회
        val trigger = algorithm.rootBlock
        return when (trigger.triggerKind) {
            TriggerKind.PRICE_PERCENT_DROP, TriggerKind.PRICE_PERCENT_RISE -> {
                val assetParam = trigger.params["asset"] as? com.amsolution.data.models.BlockParam.AssetParam
                    ?: return null
                val currentPrice = financeDataProvider.getCurrentPrice(assetParam.assetId)
                // 전일 대비 변동률 계산 필요 (실제로는 캐시된 전일 가격과 비교)
                TriggerEvent.PriceChanged(
                    assetId = assetParam.assetId,
                    assetName = assetParam.assetName,
                    currentPrice = currentPrice,
                    previousPrice = currentPrice,  // TODO: 실제 전일 가격
                    changePercent = 0.0,  // TODO: 실제 변동률
                    timestamp = LocalDateTime.now()
                )
            }
            else -> null
        }
    }

    private fun checkScheduledTrigger(
        algorithm: com.amsolution.data.models.Algorithm,
        currentTime: LocalDateTime
    ): TriggerEvent? {
        val trigger = algorithm.rootBlock
        if (trigger.triggerKind != TriggerKind.SCHEDULED_TIME) return null

        val timeParam = trigger.params["schedule"] as? com.amsolution.data.models.BlockParam.TimeParam
            ?: return null

        // Cron 표현식 파싱 및 현재 시간 일치 여부 확인
        // 실제 구현에서는 Cron4j 또는 직접 파싱
        return TriggerEvent.Scheduled(
            scheduledTime = currentTime,
            cronExpression = timeParam.cronExpression
        )
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            channelId,
            "알고리즘 실행",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "자산 관리 알고리즘 실시간 모니터링"
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(message: String): Notification {
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("AM Solution")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val POLLING_INTERVAL_MS = 60_000L  // 1분마다 폴링
    }
}
