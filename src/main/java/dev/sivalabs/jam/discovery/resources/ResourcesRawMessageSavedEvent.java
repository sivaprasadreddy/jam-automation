package dev.sivalabs.jam.discovery.resources;

public record ResourcesRawMessageSavedEvent(
        Long rawMessageId, String sourceId, SourceType sourceType, String externalId) {}
