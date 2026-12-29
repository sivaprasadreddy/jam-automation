package dev.sivalabs.jam.publishing;

import java.util.List;

/** An edition with its newsletter, and its current resources compared with those the text was generated from. */
record NewsletterDetails(Edition edition, Newsletter newsletter, List<Long> resourceIds, ResourceChanges changes) {}
