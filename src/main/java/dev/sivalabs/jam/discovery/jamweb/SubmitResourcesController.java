package dev.sivalabs.jam.discovery.jamweb;

import dev.sivalabs.jam.users.AuthUtils;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class SubmitResourcesController {
    private static final Logger LOG = LoggerFactory.getLogger(SubmitResourcesController.class);

    private final SubmitResourcesService submitResourcesService;

    SubmitResourcesController(SubmitResourcesService submitResourcesService) {
        this.submitResourcesService = submitResourcesService;
    }

    @PostMapping("/resources/submit")
    String submitResources(
            @Valid @ModelAttribute("submitResourcesForm") SubmitResourcesForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            LOG.debug("Submit resources form has validation errors: {}", bindingResult.getAllErrors());
            model.addAttribute("activeMenu", "home");
            return "home";
        }
        Long userId = AuthUtils.getCurrentUserIdOrThrow();
        Long rawMessageId = submitResourcesService.submit(form.text(), userId);
        LOG.info("Resources submitted by user {} stored as raw message {}", userId, rawMessageId);
        redirectAttributes.addFlashAttribute("successMessage", "Resources submitted successfully");
        return "redirect:/home";
    }
}
