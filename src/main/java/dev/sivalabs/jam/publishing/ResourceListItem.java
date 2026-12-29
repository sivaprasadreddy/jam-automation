package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.curation.Category;
import java.time.LocalDate;
import java.time.LocalDateTime;

record ResourceListItem(
        long id,
        String url,
        String notes,
        String status,
        Category category,
        Integer relevanceScore,
        Boolean relevant,
        LocalDate publishedOn,
        Integer ageDays,
        LocalDateTime createdAt) {}
