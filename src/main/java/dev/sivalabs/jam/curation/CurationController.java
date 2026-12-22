package dev.sivalabs.jam.curation;

import dev.sivalabs.jam.shared.PagedResult;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
class CurationController {
    private final CurationService curationService;

    CurationController(CurationService curationService) {
        this.curationService = curationService;
    }

    @GetMapping("/admin/resource-candidates")
    String candidates(@RequestParam(defaultValue = "1") long page, Model model) {
        var result = curationService.getCandidates(page);
        model.addAttribute("candidates", result.data());
        addPagination(model, result);
        return "resource-candidates";
    }

    @GetMapping("/admin/resources")
    String resources(@RequestParam(defaultValue = "1") long page, Model model) {
        var result = curationService.getResources(page);
        model.addAttribute("resources", result.data());
        addPagination(model, result);
        return "resources";
    }

    private static void addPagination(Model model, PagedResult<?> result) {
        model.addAttribute("page", result.currentPageNo());
        model.addAttribute("lastPage", Math.max(1, result.totalPages()));
    }
}
