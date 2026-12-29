package dev.sivalabs.jam.shared;

import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.ui.Model;

public final class Paging {
    private static final int PAGE_SIZE = 20;

    private Paging() {}

    /** Page numbers outside the available range give the nearest existing page. */
    public static <T> PagedResult<T> page(long pageNo, long total, PageQuery<T> query) {
        long lastPage = Math.max(1, Math.ceilDiv(total, PAGE_SIZE));
        var request = PageRequest.of((int) Math.clamp(pageNo, 1L, lastPage) - 1, PAGE_SIZE);
        return PagedResult.from(new PageImpl<>(query.find(PAGE_SIZE, request.getOffset()), request, total));
    }

    public static void addToModel(Model model, PagedResult<?> result) {
        model.addAttribute("page", result.currentPageNo());
        model.addAttribute("lastPage", Math.max(1, result.totalPages()));
    }

    public interface PageQuery<T> {
        List<T> find(int limit, long offset);
    }
}
