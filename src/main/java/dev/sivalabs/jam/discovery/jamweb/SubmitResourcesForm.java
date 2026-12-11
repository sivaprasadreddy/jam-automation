package dev.sivalabs.jam.discovery.jamweb;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record SubmitResourcesForm(
        @NotBlank(message = "Resources text is required")
        @Size(max = SubmitResourcesForm.MAX_LENGTH, message = "Resources text must be at most 4000 characters")
        String text) {
    static final int MAX_LENGTH = 4000;

    static SubmitResourcesForm empty() {
        return new SubmitResourcesForm("");
    }
}
