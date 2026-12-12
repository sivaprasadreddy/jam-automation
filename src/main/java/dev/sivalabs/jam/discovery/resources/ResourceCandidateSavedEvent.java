package dev.sivalabs.jam.discovery.resources;

import org.jspecify.annotations.Nullable;

public record ResourceCandidateSavedEvent(
        Long resourceCandidateId,
        Long rawMessageId,
        String url,
        ResourceType resourceType,
        @Nullable String notes) {}
