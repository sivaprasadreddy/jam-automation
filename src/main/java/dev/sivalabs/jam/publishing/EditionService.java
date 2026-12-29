package dev.sivalabs.jam.publishing;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import dev.sivalabs.jam.shared.PagedResult;
import dev.sivalabs.jam.shared.Paging;
import dev.sivalabs.jam.shared.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EditionService {
    private static final Logger LOG = LoggerFactory.getLogger(EditionService.class);

    private final EditionRepository editions;
    private final ResourceRepository resources;

    EditionService(EditionRepository editions, ResourceRepository resources) {
        this.editions = editions;
        this.resources = resources;
    }

    /** Returns empty if an edition already exists for that month and year. */
    @Transactional
    public Optional<Long> create(int year, int month) {
        var id = editions.create(LocalDate.of(year, month, 1));
        id.ifPresentOrElse(
                it -> LOG.info("Created JAM edition {} for {}-{}", it, year, month),
                () -> LOG.info("JAM edition for {}-{} already exists", year, month));
        return id;
    }

    @Transactional(readOnly = true)
    public PagedResult<Edition> getEditions(long pageNo) {
        return Paging.page(pageNo, editions.count(), editions::findNewestFirst);
    }

    @Transactional(readOnly = true)
    public List<Edition> getUnpublishedEditions() {
        return editions.findUnpublishedNewestFirst();
    }

    @Transactional(readOnly = true)
    public EditionDetails getEdition(long id) {
        var edition = findEdition(id);
        var byCategory = resources.findByEdition(id).stream()
                .collect(groupingBy(ResourceListItem::category, TreeMap::new, toList()));
        return new EditionDetails(edition, byCategory);
    }

    /** Lists the resources that are not in an edition. */
    @Transactional(readOnly = true)
    public PagedResult<ResourceListItem> getAvailableResources(long pageNo) {
        return Paging.page(pageNo, resources.count(), resources::findNewestFirst);
    }

    /** Adds the resources that are still available and counts the others as skipped. */
    @Transactional
    public AddResourcesResult addResources(long editionId, Collection<Long> resourceIds) {
        editions.lockUnpublished(editionId);
        var edition = findEdition(editionId);
        var ids = Set.copyOf(resourceIds);
        int added = resources.addToEdition(editionId, ids);
        int skipped = ids.size() - added;
        LOG.info("Added {} resources to JAM edition {}, skipped {}", added, editionId, skipped);
        return new AddResourcesResult(edition.title(), added, skipped);
    }

    /** Returns false if the resource is not in that edition. */
    @Transactional
    public boolean removeResource(long editionId, long resourceId) {
        editions.lockUnpublished(editionId);
        boolean removed = resources.removeFromEdition(editionId, resourceId);
        LOG.info("Remove resource {} from JAM edition {}: removed={}", resourceId, editionId, removed);
        return removed;
    }

    private Edition findEdition(long id) {
        return editions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("JAM Edition not found with id: " + id));
    }
}
