package com.cyberpatrol.scheduler;

import com.cyberpatrol.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DomainMonitorScheduler {

    private final MonitoringService monitoringService;

    /**
     * Runs daily at 02:00 AM server time to recheck monitored websites.
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void scheduledRecheck() {
        log.info("DomainMonitorScheduler triggered at 2:00 AM");
        monitoringService.runDailyRecheck();
    }
}
