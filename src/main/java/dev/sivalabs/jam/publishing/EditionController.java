package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.shared.Paging;
import dev.sivalabs.jam.shared.ResourceNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class EditionController {
    private static final String SUCCESS = "successMessage";
    private static final String ERROR = "errorMessage";

    private final EditionService editionService;
    private final NewsletterService newsletterService;

    EditionController(EditionService editionService, NewsletterService newsletterService) {
        this.editionService = editionService;
        this.newsletterService = newsletterService;
    }

    @GetMapping("/admin/editions")
    String editions(@RequestParam(defaultValue = "1") long page, Model model) {
        var result = editionService.getEditions(page);
        model.addAttribute("editions", result.data());
        Paging.addToModel(model, result);
        return "editions";
    }

    @GetMapping("/admin/editions/new")
    String createForm(Model model) {
        model.addAttribute("createEditionForm", CreateEditionForm.empty());
        return "edition-create";
    }

    @PostMapping("/admin/editions")
    String create(
            @Valid @ModelAttribute("createEditionForm") CreateEditionForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "edition-create";
        }
        var id = editionService.create(form.year(), form.month());
        if (id.isEmpty()) {
            bindingResult.rejectValue("month", "duplicate", "An edition already exists for this month and year");
            return "edition-create";
        }
        redirectAttributes.addFlashAttribute(SUCCESS, "JAM Edition created successfully");
        return "redirect:/admin/editions/" + id.get();
    }

    @GetMapping("/admin/editions/{id}")
    String edition(@PathVariable long id, Model model) {
        var details = editionService.getEdition(id);
        model.addAttribute("edition", details.edition());
        model.addAttribute("resourcesByCategory", details.resourcesByCategory());
        model.addAttribute("details", newsletterService.find(id).orElse(null));
        return "edition";
    }

    @GetMapping("/admin/resources")
    String resources(@RequestParam(defaultValue = "1") long page, Model model) {
        var result = editionService.getAvailableResources(page);
        model.addAttribute("resources", result.data());
        model.addAttribute("editions", editionService.getUnpublishedEditions());
        Paging.addToModel(model, result);
        return "resources";
    }

    @PostMapping("/admin/resources/add-to-edition")
    String addResources(
            @RequestParam(required = false) List<Long> resourceIds,
            @RequestParam(required = false) Long editionId,
            @RequestParam(defaultValue = "1") long page,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addAttribute("page", page);
        if (resourceIds == null || resourceIds.isEmpty()) {
            redirectAttributes.addFlashAttribute(ERROR, "Select at least one resource");
        } else if (editionId == null) {
            redirectAttributes.addFlashAttribute(ERROR, "Select a JAM Edition");
        } else {
            try {
                var result = editionService.addResources(editionId, resourceIds);
                redirectAttributes.addFlashAttribute(result.added() > 0 ? SUCCESS : ERROR, message(result));
            } catch (EditionActionException e) {
                redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            } catch (ResourceNotFoundException e) {
                redirectAttributes.addFlashAttribute(ERROR, "The selected JAM Edition does not exist");
            }
        }
        return "redirect:/admin/resources";
    }

    @PostMapping("/admin/editions/{id}/resources/{resourceId}/remove")
    String removeResource(@PathVariable long id, @PathVariable long resourceId, RedirectAttributes redirectAttributes) {
        try {
            if (editionService.removeResource(id, resourceId)) {
                redirectAttributes.addFlashAttribute(SUCCESS, "Resource removed from this edition");
            } else {
                redirectAttributes.addFlashAttribute(ERROR, "The resource is no longer in this edition");
            }
        } catch (EditionActionException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/admin/editions/" + id;
    }

    private static String message(AddResourcesResult result) {
        var message = "%d added to %s".formatted(result.added(), result.editionTitle());
        return result.skipped() == 0
                ? message
                : message + ", %d skipped because they are no longer available".formatted(result.skipped());
    }
}
