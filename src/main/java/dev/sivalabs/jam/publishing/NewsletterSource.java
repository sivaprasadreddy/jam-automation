package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.curation.Category;

/** A resource as input for the newsletter text. The page content is null if it is not known. */
record NewsletterSource(long id, String url, String notes, Category category, String pageContent) {}
