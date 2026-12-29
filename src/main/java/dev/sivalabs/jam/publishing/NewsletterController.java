package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.shared.ResourceNotFoundException;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/editions/{id}")
class NewsletterController {
    private static final String SUCCESS = "successMessage";
    private static final String ERROR = "errorMessage";
    private static final MediaType MARKDOWN = new MediaType("text", "markdown", StandardCharsets.UTF_8);

    private final NewsletterService newsletterService;

    NewsletterController(NewsletterService newsletterService) {
        this.newsletterService = newsletterService;
    }

    @PostMapping("/draft/generate")
    String generate(
            @PathVariable long id,
            @RequestParam(required = false) Long version,
            RedirectAttributes redirectAttributes) {
        try {
            newsletterService.generate(id, version);
        } catch (EditionActionException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return "redirect:/admin/editions/" + id;
        }
        redirectAttributes.addFlashAttribute(SUCCESS, "Newsletter draft generated");
        return "redirect:/admin/editions/" + id + "/draft";
    }

    @GetMapping("/draft")
    String draft(@PathVariable long id, Model model) {
        var details = find(id, false);
        var newsletter = details.newsletter();
        model.addAttribute("details", details);
        model.addAttribute("draftForm", new DraftForm(newsletter.content(), newsletter.version()));
        return "newsletter-draft";
    }

    @PostMapping("/draft")
    String saveDraft(
            @PathVariable long id,
            @Valid @ModelAttribute("draftForm") DraftForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                newsletterService.saveDraft(id, form.content(), form.version());
                redirectAttributes.addFlashAttribute(SUCCESS, "Newsletter draft saved");
                return "redirect:/admin/editions/" + id + "/draft";
            } catch (EditionActionException e) {
                model.addAttribute(ERROR, e.getMessage());
            }
        }
        model.addAttribute("details", newsletterService.find(id).orElseThrow(() -> notFound(id)));
        return "newsletter-draft";
    }

    @GetMapping("/draft/preview")
    String preview(@PathVariable long id, Model model) {
        return newsletter(find(id, false), model);
    }

    @PostMapping("/publish")
    String publish(
            @PathVariable long id,
            @RequestParam(required = false) Long version,
            @RequestParam(defaultValue = "") List<Long> resourceIds,
            RedirectAttributes redirectAttributes) {
        try {
            newsletterService.publish(id, version, resourceIds);
        } catch (EditionActionException e) {
            redirectAttributes.addFlashAttribute(ERROR, e.getMessage());
            return "redirect:/admin/editions/" + id;
        }
        redirectAttributes.addFlashAttribute(SUCCESS, "Newsletter published");
        return "redirect:/admin/editions/" + id + "/newsletter";
    }

    @GetMapping("/newsletter")
    String published(@PathVariable long id, Model model) {
        return newsletter(find(id, true), model);
    }

    @GetMapping("/newsletter/download")
    ResponseEntity<byte[]> download(@PathVariable long id) {
        var details = find(id, true);
        var disposition = ContentDisposition.attachment()
                .filename(details.edition().fileName())
                .build();
        return ResponseEntity.ok()
                .contentType(MARKDOWN)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(details.newsletter().content().getBytes(StandardCharsets.UTF_8));
    }

    private static String newsletter(NewsletterDetails details, Model model) {
        model.addAttribute("details", details);
        model.addAttribute(
                "newsletterHtml", NewsletterMarkdown.toHtml(details.newsletter().content()));
        return "newsletter";
    }

    private NewsletterDetails find(long id, boolean published) {
        return newsletterService
                .find(id)
                .filter(details -> details.edition().isPublished() == published)
                .orElseThrow(() -> notFound(id));
    }

    private static ResourceNotFoundException notFound(long id) {
        return new ResourceNotFoundException("Newsletter not found for JAM Edition with id: " + id);
    }
}
