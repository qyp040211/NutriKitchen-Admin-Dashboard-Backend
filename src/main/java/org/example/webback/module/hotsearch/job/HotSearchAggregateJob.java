package org.example.webback.module.hotsearch.job;

import org.example.webback.module.hotsearch.service.HotSearchService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class HotSearchAggregateJob {
    private final HotSearchService hotSearchService;

    public HotSearchAggregateJob(HotSearchService hotSearchService) {
        this.hotSearchService = hotSearchService;
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void run() {
        hotSearchService.aggregate(LocalDate.now());
    }
}

