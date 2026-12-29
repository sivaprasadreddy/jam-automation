package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.curation.Category;
import java.util.List;
import java.util.Map;

record EditionDetails(Edition edition, Map<Category, List<ResourceListItem>> resourcesByCategory) {}
