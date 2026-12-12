package dev.sivalabs.jam.discovery.resources;

import java.util.List;

/**
 * Structured output wrapper for the resources identified by AI.
 */
record IdentifiedResources(List<IdentifiedResource> resources) {}
