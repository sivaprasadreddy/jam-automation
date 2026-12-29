package dev.sivalabs.jam.publishing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record DraftForm(
        @NotBlank(message = "Newsletter text is required") String content,
        @NotNull(message = "The draft version is missing") Long version) {}
