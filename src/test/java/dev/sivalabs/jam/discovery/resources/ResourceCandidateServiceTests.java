package dev.sivalabs.jam.discovery.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import dev.sivalabs.jam.BaseIT;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionTemplate;

@Sql("/test-data.sql")
@RecordApplicationEvents
class ResourceCandidateServiceTests extends BaseIT {

    @Autowired
    ResourceCandidateService resourceCandidateService;

    @Autowired
    JdbcClient jdbcClient;

    @Autowired
    ApplicationEvents events;

    @Autowired
    TransactionTemplate transactionTemplate;

    @MockitoBean
    ResourceExtractionService resourceExtractionService;

    @Test
    void shouldSaveCandidatesAndSkipDuplicates() {
        insertRawMessage(1L, "https://spring.io/blog Spring blog");
        insertRawMessage(2L, "https://spring.io/blog again and https://youtu.be/abc");

        given(resourceExtractionService.extractResources(anyString()))
                .willReturn(
                        List.of(new IdentifiedResource("https://spring.io/blog", ResourceType.ARTICLE, "Spring blog")))
                .willReturn(List.of(
                        new IdentifiedResource("https://spring.io/blog", ResourceType.ARTICLE, null),
                        new IdentifiedResource("https://youtu.be/abc", ResourceType.VIDEO, null)));

        resourceCandidateService.processRawMessage(1L);
        resourceCandidateService.processRawMessage(2L);

        var rows = jdbcClient
                .sql("select raw_message_id, url, resource_type, notes from resource_candidates order by id")
                .query()
                .listOfRows();
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).get("raw_message_id")).isEqualTo(1L);
        assertThat(rows.get(0).get("url")).isEqualTo("https://spring.io/blog");
        assertThat(rows.get(0).get("resource_type")).isEqualTo("ARTICLE");
        assertThat(rows.get(0).get("notes")).isEqualTo("Spring blog");
        assertThat(rows.get(1).get("raw_message_id")).isEqualTo(2L);
        assertThat(rows.get(1).get("url")).isEqualTo("https://youtu.be/abc");
        assertThat(rows.get(1).get("resource_type")).isEqualTo("VIDEO");

        var published = events.stream(ResourceCandidateSavedEvent.class).toList();
        assertThat(published)
                .extracting(ResourceCandidateSavedEvent::url)
                .containsExactly("https://spring.io/blog", "https://youtu.be/abc");
        assertThat(published.get(1).rawMessageId()).isEqualTo(2L);
        assertThat(published.get(1).resourceType()).isEqualTo(ResourceType.VIDEO);
    }

    @Test
    void shouldSkipWhenNoResourcesIdentified() {
        insertRawMessage(1L, "no links here");
        given(resourceExtractionService.extractResources(anyString())).willReturn(List.of());

        resourceCandidateService.processRawMessage(1L);

        var count = jdbcClient
                .sql("select count(*) from resource_candidates")
                .query(Long.class)
                .single();
        assertThat(count).isZero();
        assertThat(events.stream(ResourceCandidateSavedEvent.class)).isEmpty();
    }

    private void insertRawMessage(Long id, String text) {
        var payload = "{\"text\": \"" + text + "\"}";
        transactionTemplate.executeWithoutResult(status -> jdbcClient
                .sql("insert into raw_messages(id, source_id, source_type, external_id, raw_payload, content_payload,"
                        + " discovered_at) values (?, 'JAMWEB', 'JAMWEB', ?, ?::jsonb, ?::jsonb, CURRENT_TIMESTAMP)")
                .params(id, "ext-" + id, payload, payload)
                .update());
    }
}
