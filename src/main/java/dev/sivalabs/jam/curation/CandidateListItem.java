package dev.sivalabs.jam.curation;

import java.time.LocalDate;
import java.time.LocalDateTime;

record CandidateListItem(
        String url,
        String notes,
        String status,
        Category category,
        String resourceType,
        Integer relevanceScore,
        Boolean relevant,
        LocalDate publishedOn,
        Integer ageDays,
        LocalDateTime createdAt) {}
