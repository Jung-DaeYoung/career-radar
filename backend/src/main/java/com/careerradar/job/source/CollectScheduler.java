package com.careerradar.job.source;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Collects every configured source on a cron (KST), as trigger SCHEDULED. Also closes expired postings, so OPEN does not
 * lag past a deadline when nobody presses "collect". Disable with COLLECT_CRON=- .
 */
@Component
class CollectScheduler {

    private final CollectService collect;

    CollectScheduler(CollectService collect) {
        this.collect = collect;
    }

    @Scheduled(cron = "${collect.cron}", zone = "Asia/Seoul")
    void run() {
        collect.collect(null, "SCHEDULED"); // each source is isolated and recorded; nothing here can throw past it
    }
}
