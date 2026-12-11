package dev.sivalabs.jam.discovery.jamweb;

import java.time.Instant;

record JamWebPayload(String text, Long submittedBy, Instant submittedAt) {}
