package dev.sivalabs.jam.discovery.jamweb;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Supplies an empty "Submit Resources" form to the Home page without coupling the home module to this one. */
@ControllerAdvice(basePackages = "dev.sivalabs.jam.home")
class SubmitResourcesFormAdvice {

    @ModelAttribute
    void addSubmitResourcesForm(Model model) {
        if (!model.containsAttribute("submitResourcesForm")) {
            model.addAttribute("submitResourcesForm", SubmitResourcesForm.empty());
        }
    }
}
