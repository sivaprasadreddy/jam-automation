package dev.sivalabs.jam.discovery.resources;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RawMessageService {
    private static final Logger LOG = LoggerFactory.getLogger(RawMessageService.class);

    private final RawMessageRepository rawMessageRepository;
    private final ApplicationEventPublisher eventPublisher;

    RawMessageService(RawMessageRepository rawMessageRepository, ApplicationEventPublisher eventPublisher) {
        this.rawMessageRepository = rawMessageRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Long saveRawMessage(CreateRawMessageCommand cmd) {
        LOG.debug(
                "Saving raw message: sourceType={}, sourceId={}, externalId={}",
                cmd.sourceType(),
                cmd.sourceId(),
                cmd.externalId());
        var entity = new RawMessageEntity();
        entity.setSourceId(cmd.sourceId());
        entity.setSourceType(cmd.sourceType());
        entity.setExternalId(cmd.externalId());
        entity.setRawPayload(cmd.rawPayload());
        entity.setContentPayload(cmd.contentPayload());
        entity.setDiscoveredAt(cmd.discoveredAt());
        entity.setPublishedAt(null);
        var saved = rawMessageRepository.save(entity);
        LOG.info("Saved raw message id={}, externalId={}", saved.getId(), saved.getExternalId());

        var event = new ResourcesRawMessageSavedEvent(
                saved.getId(), saved.getSourceId(), saved.getSourceType(), saved.getExternalId());
        eventPublisher.publishEvent(event);
        LOG.debug("Published {}", event);
        return saved.getId();
    }
}
