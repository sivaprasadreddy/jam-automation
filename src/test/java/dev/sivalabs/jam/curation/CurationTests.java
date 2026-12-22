package dev.sivalabs.jam.curation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dev.sivalabs.jam.BaseIT;
import dev.sivalabs.jam.shared.ai.AiChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionTemplate;

@Sql("/test-data.sql")
class CurationTests extends BaseIT {
    @Test
    @WithUserDetails("admin@gmail.com")
    void evaluatesAndListsCandidates(
            @Autowired JdbcClient db, @Autowired TransactionTemplate tx, @Autowired CandidateRepository candidates) {
        for (var path : new String[] {"/admin/resource-candidates", "/admin/resources"}) {
            assertThat(mvc.get().uri(path)).bodyText().contains("No entries on this page.", "Page 1 of 1");
        }
        tx.executeWithoutResult(status -> {
            db.sql("""
            insert into raw_messages(id,source_id,source_type,external_id,raw_payload,content_payload,discovered_at)
            values(1,'1','JAMWEB','1','{}','{}',now())
            """).update();
            db.sql("""
            insert into resource_candidates(id,raw_message_id,url,resource_type)
            select n,1,'https://example.org/'||n,'ARTICLE' from generate_series(1,21) n
            """).update();
        });
        var fetcher = mock(PageFetcher.class);
        var ai = mock(AiChatService.class);
        when(fetcher.fetch(anyString(), anyString())).thenReturn("Java");
        when(ai.chat(anyString(), eq("Java"), eq(Evaluation.class)))
                .thenThrow(new IllegalArgumentException("invalid response"))
                .thenReturn(new Evaluation(Category.JAVA_NEWS, true, 76, null))
                .thenReturn(new Evaluation(Category.AI, false, 99, null))
                .thenReturn(new Evaluation(Category.AI, true, 75, null));
        new CandidateProcessingService(candidates, fetcher, new CandidateEvaluationService(ai)).processNewCandidates();
        assertThat(db.sql("select resource_candidate_id from resources where status='PENDING'")
                        .query(Long.class)
                        .list())
                .containsExactly(2L);
        assertThat(db.sql("select status from resource_candidates where id=1")
                        .query(String.class)
                        .single())
                .isEqualTo("EVALUATION_FAILED");
        assertThat(db.sql(
                                "select count(*) from resource_candidates where status='EVALUATED' and resource_content='Java'")
                        .query(Integer.class)
                        .single())
                .isEqualTo(19);
        assertThat(mvc.get().uri("/home")).bodyText().contains("Resource Candidates");
        assertThat(mvc.get().uri("/admin/resource-candidates"))
                .bodyText()
                .contains(
                        "href=\"https://example.org/21\"",
                        "target=\"_blank\"",
                        "rel=\"noopener noreferrer\"",
                        "ARTICLE",
                        "Relevancy Score",
                        "75/100",
                        "Next",
                        "First",
                        "Previous",
                        "Last",
                        "Page 1 of 2",
                        "value=\"2\"");
        assertThat(mvc.get().uri("/admin/resource-candidates?page=2"))
                .bodyText()
                .contains("EVALUATION_FAILED", "Page 2 of 2")
                .doesNotContain("example.org/21");
        assertThat(mvc.get().uri("/admin/resource-candidates?page=99"))
                .bodyText()
                .contains("Page 2 of 2");
        assertThat(mvc.get().uri("/admin/resources"))
                .bodyText()
                .contains(
                        "href=\"https://example.org/2\"",
                        "target=\"_blank\"",
                        "rel=\"noopener noreferrer\"",
                        "PENDING",
                        "Java news",
                        "Yes",
                        "76/100",
                        "Recency",
                        "Page 1 of 1",
                        "Unknown");
    }

    @Test
    @WithUserDetails("siva@gmail.com")
    void requiresAdmin() {
        assertThat(mvc.get().uri("/admin/resources")).hasStatus(403);
        assertThat(mvc.get().uri("/admin/resource-candidates")).hasStatus(403);
        assertThat(mvc.get().uri("/home")).bodyText().doesNotContain("Resource Candidates");
    }
}
