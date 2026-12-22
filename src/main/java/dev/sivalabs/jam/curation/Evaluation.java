package dev.sivalabs.jam.curation;

import java.time.LocalDate;

record Evaluation(Category category, Boolean relevant, Integer relevanceScore, LocalDate publishedOn) {
    private static final int MIN_RESOURCE_SCORE = 75;

    Evaluation {
        if (category == null
                || relevant == null
                || relevanceScore == null
                || relevanceScore < 0
                || relevanceScore > 100) throw new IllegalArgumentException("Invalid evaluation");
    }

    boolean qualifiesAsResource() {
        return relevant && relevanceScore > MIN_RESOURCE_SCORE;
    }
}
