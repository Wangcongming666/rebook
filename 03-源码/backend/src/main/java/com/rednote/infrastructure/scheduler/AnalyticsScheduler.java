package com.rednote.infrastructure.scheduler;

import com.rednote.domain.analytics.AnalyticsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时预计算日统计宽表任务（满足 C4 统计分析策略）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsScheduler {

    private final AnalyticsRepository analyticsRepository;

    @Scheduled(cron = "0 0/30 * * * ?")
    public void recomputeDailyStats() {
        try {
            analyticsRepository.recomputeTodayStats();
            log.info("定时任务：创作者日统计宽表预计算完成");
        } catch (Exception e) {
            log.error("定时任务：创作者日统计宽表预计算失败", e);
        }
    }
}
