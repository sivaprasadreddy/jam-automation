package dev.sivalabs.jam.discovery.resources;

import org.jspecify.annotations.Nullable;

/**
 * A resource identified by AI from a raw message text.
 */
record IdentifiedResource(
        String url, ResourceType resourceType, @Nullable String notes) {}
