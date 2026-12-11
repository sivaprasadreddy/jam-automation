package dev.sivalabs.jam.discovery.jamweb;

import dev.sivalabs.jam.discovery.resources.CreateRawMessageCommand;
import dev.sivalabs.jam.discovery.resources.RawMessageService;
import dev.sivalabs.jam.discovery.resources.SourceType;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
class SubmitResourcesService {
    private static final Logger LOG = LoggerFactory.getLogger(SubmitResourcesService.class);
    private static final String SOURCE_ID = "JAMWEB";

    private final RawMessageService rawMessageService;
    private final JsonMapper jsonMapper;

    SubmitResourcesService(RawMessageService rawMessageService, JsonMapper jsonMapper) {
        this.rawMessageService = rawMessageService;
        this.jsonMapper = jsonMapper;
    }

    public Long submit(String text, Long userId) {
        var submittedAt = Instant.now();
        var externalId = UUID.randomUUID().toString();
        LOG.info("User {} submitted resources ({} chars), externalId={}", userId, text.length(), externalId);
        String payload = jsonMapper.writeValueAsString(new JamWebPayload(text, userId, submittedAt));
        var cmd = new CreateRawMessageCommand(SOURCE_ID, SourceType.JAMWEB, externalId, payload, payload, submittedAt);
        return rawMessageService.saveRawMessage(cmd);
    }
}
