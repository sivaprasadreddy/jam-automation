package dev.sivalabs.jam.curation;

import dev.sivalabs.jam.shared.PagedResult;
import dev.sivalabs.jam.shared.Paging;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CurationService {
    private final CandidateRepository candidates;

    CurationService(CandidateRepository candidates) {
        this.candidates = candidates;
    }

    @Transactional(readOnly = true)
    public PagedResult<CandidateListItem> getCandidates(long pageNo) {
        return Paging.page(pageNo, candidates.count(), candidates::findNewestFirst);
    }
}
