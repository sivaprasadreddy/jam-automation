package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.shared.ResourceNotFoundException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class NewsletterService {
    private static final Logger LOG = LoggerFactory.getLogger(NewsletterService.class);

    private final EditionRepository editions;
    private final ResourceRepository resources;
    private final NewsletterRepository newsletters;
    private final NewsletterGenerationService generator;
    private final TransactionTemplate tx;

    NewsletterService(
            EditionRepository editions,
            ResourceRepository resources,
            NewsletterRepository newsletters,
            NewsletterGenerationService generator,
            TransactionTemplate tx) {
        this.editions = editions;
        this.resources = resources;
        this.newsletters = newsletters;
        this.generator = generator;
        this.tx = tx;
    }

    /** Returns empty if the edition does not exist or has no newsletter text yet. */
    @Transactional(readOnly = true)
    public Optional<NewsletterDetails> find(long editionId) {
        return editions.findById(editionId)
                .flatMap(edition -> newsletters
                        .find(editionId)
                        .map(newsletter -> new NewsletterDetails(
                                edition,
                                newsletter,
                                resources.findIdsByEdition(editionId),
                                newsletters.findResourceChanges(editionId))));
    }

    /**
     * Creates or replaces the draft. No transaction is open during the AI call, so the edition is checked again after it.
     *
     * @param version the version of the draft to replace, or null if there is none
     */
    void generate(long editionId, Long version) {
        var edition = editions.findById(editionId)
                .orElseThrow(() -> new ResourceNotFoundException("JAM Edition not found with id: " + editionId));
        if (edition.isPublished()) {
            throw new EditionActionException("This edition is already published");
        }
        if (!hasVersion(editionId, version)) {
            throw new EditionActionException("The draft has changed. Review it before regenerating");
        }
        var sources = resources.findNewsletterSources(editionId);
        if (sources.isEmpty()) {
            throw new EditionActionException("Add at least one resource before generating a draft");
        }
        var content = generateContent(edition, sources);
        tx.executeWithoutResult(status -> {
            editions.lockUnpublished(editionId);
            if (!hasVersion(editionId, version)) {
                throw new EditionActionException(
                        "The draft was changed while a new one was being generated, so the new one was discarded");
            }
            newsletters.saveGenerated(
                    editionId,
                    content,
                    sources.stream().map(NewsletterSource::id).toList());
        });
        LOG.info("Generated newsletter draft for JAM edition {} from {} resources", editionId, sources.size());
    }

    @Transactional
    public void saveDraft(long editionId, String content, long version) {
        editions.lockUnpublished(editionId);
        // Browsers submit line breaks as CRLF.
        if (!newsletters.update(editionId, content.replace("\r\n", "\n"), version)) {
            throw new EditionActionException("The draft was changed after you opened it, so your text was not saved. "
                    + "Copy your text and open the current draft to continue");
        }
        LOG.info("Saved newsletter draft for JAM edition {}", editionId);
    }

    /** Publishes the draft if it and the resources are still those that the admin confirmed. */
    @Transactional
    public void publish(long editionId, Long version, Collection<Long> resourceIds) {
        editions.lockUnpublished(editionId);
        var newsletter = newsletters
                .find(editionId)
                .orElseThrow(() -> new EditionActionException("Generate a draft before publishing"));
        var currentIds = resources.findIdsByEdition(editionId);
        if (currentIds.isEmpty()) {
            throw new EditionActionException("Add at least one resource before publishing");
        }
        if (version == null
                || version != newsletter.version()
                || !Set.copyOf(currentIds).equals(Set.copyOf(resourceIds))) {
            throw new EditionActionException(
                    "The draft or the resources have changed. Review the edition again before publishing");
        }
        editions.markPublished(editionId);
        resources.markPublished(editionId);
        LOG.info("Published JAM edition {} with {} resources", editionId, currentIds.size());
    }

    private String generateContent(Edition edition, List<NewsletterSource> sources) {
        try {
            return generator.generate(edition.title(), sources);
        } catch (RuntimeException ex) {
            LOG.warn("Generating the newsletter draft for JAM edition {} failed", edition.id(), ex);
            throw new EditionActionException("The newsletter draft could not be generated. Please try again");
        }
    }

    private boolean hasVersion(long editionId, Long version) {
        return newsletters.find(editionId).map(Newsletter::version).equals(Optional.ofNullable(version));
    }
}
