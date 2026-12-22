package dev.sivalabs.jam.curation;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ResourceCandidatesProcessingJob {
    private final CandidateProcessingService processor;

    ResourceCandidatesProcessingJob(CandidateProcessingService processor) {
        this.processor = processor;
    }

    @Scheduled(cron = "${app.curation.cron:0 * * * * *}")
    void run() {
        processor.processNewCandidates();
    }
}
