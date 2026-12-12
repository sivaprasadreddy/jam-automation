package dev.sivalabs.jam.discovery.resources;

import dev.sivalabs.jam.shared.ai.AiChatService;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Uses AI to identify resources (URLs) mentioned in a free-form text.
 */
@Service
class ResourceExtractionService {
    private static final Logger LOG = LoggerFactory.getLogger(ResourceExtractionService.class);

    private static final String SYSTEM_PROMPT = """
            You extract learning resources from a message.
            Identify every distinct URL in the message and, for each one, return:
            - url: the exact URL as it appears in the message.
            - resourceType: one of ARTICLE, VIDEO, OTHER.
              Use VIDEO for video content (e.g. YouTube, Vimeo), ARTICLE for blog posts,
              articles, documentation or tutorials, and OTHER for anything else.
            - notes: any comment the author wrote about that URL, or null if there is none.
            Do not invent URLs. If the message contains no URLs, return an empty list.
            """;

    private final AiChatService aiChatService;

    ResourceExtractionService(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    public List<IdentifiedResource> extractResources(String text) {
        LOG.debug("Extracting resources from text ({} chars) using AI", text.length());
        var result = aiChatService.chat(SYSTEM_PROMPT, text, IdentifiedResources.class);
        if (result == null || result.resources() == null) {
            return List.of();
        }
        var resources = result.resources().stream()
                .filter(Objects::nonNull)
                .filter(r -> r.url() != null && !r.url().isBlank())
                .map(r -> new IdentifiedResource(
                        r.url().strip(), r.resourceType() == null ? ResourceType.OTHER : r.resourceType(), r.notes()))
                .toList();
        LOG.debug("AI identified {} resource(s)", resources.size());
        return resources;
    }
}
