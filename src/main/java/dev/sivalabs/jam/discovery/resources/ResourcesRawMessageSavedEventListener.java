package dev.sivalabs.jam.discovery.resources;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class ResourcesRawMessageSavedEventListener {
    private static final Logger LOG = LoggerFactory.getLogger(ResourcesRawMessageSavedEventListener.class);

    private final ResourceCandidateService resourceCandidateService;

    ResourcesRawMessageSavedEventListener(ResourceCandidateService resourceCandidateService) {
        this.resourceCandidateService = resourceCandidateService;
    }

    @ApplicationModuleListener
    public void handle(ResourcesRawMessageSavedEvent event) {
        LOG.info(
                "Received ResourcesRawMessageSavedEvent: rawMessageId={}, sourceId={}, sourceType={}, externalId={}",
                event.rawMessageId(),
                event.sourceId(),
                event.sourceType(),
                event.externalId());
        resourceCandidateService.processRawMessage(event.rawMessageId());
    }
}
