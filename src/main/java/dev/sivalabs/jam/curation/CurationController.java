package dev.sivalabs.jam.curation;

import dev.sivalabs.jam.shared.Paging;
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
        Paging.addToModel(model, result);
        return "resource-candidates";
    }
}
