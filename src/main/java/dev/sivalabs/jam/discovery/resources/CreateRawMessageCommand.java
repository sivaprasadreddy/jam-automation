package dev.sivalabs.jam.discovery.resources;

import java.time.Instant;

/**
 * Command to store a raw message discovered from a source.
 * Payloads are JSON documents.
 */
public record CreateRawMessageCommand(
        String sourceId,
        SourceType sourceType,
        String externalId,
        String rawPayload,
        String contentPayload,
        Instant discoveredAt) {}
