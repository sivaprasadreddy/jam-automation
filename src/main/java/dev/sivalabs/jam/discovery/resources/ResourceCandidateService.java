package dev.sivalabs.jam.discovery.resources;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
class ResourceCandidateService {
    private static final Logger LOG = LoggerFactory.getLogger(ResourceCandidateService.class);

    private final RawMessageRepository rawMessageRepository;
    private final ResourceCandidateRepository resourceCandidateRepository;
    private final ResourceExtractionService resourceExtractionService;
    private final ApplicationEventPublisher eventPublisher;
    private final JsonMapper jsonMapper;

    ResourceCandidateService(
            RawMessageRepository rawMessageRepository,
            ResourceCandidateRepository resourceCandidateRepository,
            ResourceExtractionService resourceExtractionService,
            ApplicationEventPublisher eventPublisher,
            JsonMapper jsonMapper) {
        this.rawMessageRepository = rawMessageRepository;
        this.resourceCandidateRepository = resourceCandidateRepository;
        this.resourceExtractionService = resourceExtractionService;
        this.eventPublisher = eventPublisher;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public void processRawMessage(Long rawMessageId) {
        LOG.info("Processing raw message id={}", rawMessageId);
        var rawMessage = rawMessageRepository.findById(rawMessageId).orElse(null);
        if (rawMessage == null) {
            LOG.warn("Raw message id={} not found, skipping processing", rawMessageId);
            return;
        }
        var text = extractText(rawMessage.getContentPayload());
        if (text == null || text.isBlank()) {
            LOG.warn("Raw message id={} has no text in content_payload, skipping processing", rawMessageId);
            return;
        }

        var resources = resourceExtractionService.extractResources(text);
        if (resources.isEmpty()) {
            LOG.warn("No resources identified in raw message id={}, skipping processing", rawMessageId);
            return;
        }
        LOG.info("Identified {} resource(s) in raw message id={}", resources.size(), rawMessageId);

        int saved = 0;
        for (IdentifiedResource resource : resources) {
            if (saveCandidate(rawMessageId, resource)) {
                saved++;
            }
        }
        LOG.info(
                "Finished processing raw message id={}: saved {} of {} resource candidate(s)",
                rawMessageId,
                saved,
                resources.size());
    }

    private boolean saveCandidate(Long rawMessageId, IdentifiedResource resource) {
        if (resourceCandidateRepository.existsByUrl(resource.url())) {
            LOG.info("Skipping duplicate resource url={} from raw message id={}", resource.url(), rawMessageId);
            return false;
        }
        var entity = new ResourceCandidateEntity();
        entity.setRawMessageId(rawMessageId);
        entity.setUrl(resource.url());
        entity.setResourceType(resource.resourceType());
        entity.setNotes(resource.notes());
        var saved = resourceCandidateRepository.saveAndFlush(entity);
        LOG.info(
                "Saved resource candidate id={}, url={}, type={}, rawMessageId={}",
                saved.getId(),
                saved.getUrl(),
                saved.getResourceType(),
                rawMessageId);

        var event = new ResourceCandidateSavedEvent(
                saved.getId(), rawMessageId, saved.getUrl(), saved.getResourceType(), saved.getNotes());
        eventPublisher.publishEvent(event);
        LOG.debug("Published {}", event);
        return true;
    }

    private String extractText(String contentPayload) {
        var textNode = jsonMapper.readTree(contentPayload).get("text");
        return textNode == null || textNode.isNull() ? null : textNode.asString();
    }
}
