package dev.sivalabs.jam.curation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class CandidateProcessingService {
    private static final Logger LOG = LoggerFactory.getLogger(CandidateProcessingService.class);
    private static final int BATCH_SIZE = 20;

    private final CandidateRepository candidates;
    private final PageFetcher fetcher;
    private final CandidateEvaluationService evaluator;

    CandidateProcessingService(
            CandidateRepository candidates, PageFetcher fetcher, CandidateEvaluationService evaluator) {
        this.candidates = candidates;
        this.fetcher = fetcher;
        this.evaluator = evaluator;
    }

    void processNewCandidates() {
        candidates.findNew(BATCH_SIZE).forEach(this::process);
    }

    private void process(Candidate candidate) {
        long id = candidate.id();
        String expectedStatus = "NEW";
        try {
            LOG.info("Fetching {} candidate {}", candidate.resourceType(), id);
            String content = fetcher.fetch(candidate.url(), candidate.resourceType());
            if (!candidates.markProcessed(id, content)) return;
            expectedStatus = "PROCESSED";
            LOG.info("Evaluating candidate {}", id);
            var evaluation = evaluator.evaluate(content);
            candidates.saveEvaluation(id, evaluation);
            LOG.info("Evaluated candidate {} with score {}", id, evaluation.relevanceScore());
        } catch (RuntimeException ex) {
            LOG.warn("Candidate {} failed in state {}", id, expectedStatus, ex);
            candidates.markFailed(id, expectedStatus);
        }
    }
}
