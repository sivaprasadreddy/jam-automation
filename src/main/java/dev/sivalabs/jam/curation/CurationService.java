package dev.sivalabs.jam.curation;

import dev.sivalabs.jam.shared.PagedResult;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CurationService {
    private static final int PAGE_SIZE = 20;

    private final CandidateRepository candidates;
    private final ResourceRepository resources;

    CurationService(CandidateRepository candidates, ResourceRepository resources) {
        this.candidates = candidates;
        this.resources = resources;
    }

    @Transactional(readOnly = true)
    public PagedResult<CandidateListItem> getCandidates(long pageNo) {
        return page(pageNo, candidates.count(), candidates::findNewestFirst);
    }

    @Transactional(readOnly = true)
    public PagedResult<ResourceListItem> getResources(long pageNo) {
        return page(pageNo, resources.count(), resources::findNewestFirst);
    }

    /** Page numbers outside the available range give the nearest existing page. */
    private static <T> PagedResult<T> page(long pageNo, long total, PageQuery<T> query) {
        long lastPage = Math.max(1, Math.ceilDiv(total, PAGE_SIZE));
        var request = PageRequest.of((int) Math.clamp(pageNo, 1L, lastPage) - 1, PAGE_SIZE);
        return PagedResult.from(new PageImpl<>(query.find(PAGE_SIZE, request.getOffset()), request, total));
    }

    private interface PageQuery<T> {
        List<T> find(int limit, long offset);
    }
}
