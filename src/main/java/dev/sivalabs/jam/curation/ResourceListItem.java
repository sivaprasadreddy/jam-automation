package dev.sivalabs.jam.curation;

import java.time.LocalDate;
import java.time.LocalDateTime;

record ResourceListItem(
        String url,
        String notes,
        String status,
        Category category,
        Integer relevanceScore,
        Boolean relevant,
        LocalDate publishedOn,
        Integer ageDays,
        LocalDateTime createdAt) {}
