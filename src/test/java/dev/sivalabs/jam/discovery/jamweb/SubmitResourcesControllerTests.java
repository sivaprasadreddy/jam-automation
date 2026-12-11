package dev.sivalabs.jam.discovery.jamweb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import dev.sivalabs.jam.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.jdbc.Sql;

@Sql("/test-data.sql")
class SubmitResourcesControllerTests extends BaseIT {

    @Autowired
    JdbcClient jdbcClient;

    @Test
    @WithUserDetails("siva@gmail.com")
    void shouldShowSubmitResourcesFormOnHome() {
        var result = mvc.get().uri("/home");

        assertThat(result).hasStatusOk();
        assertThat(result).bodyText().contains("Submit Resources");
    }

    @Test
    @WithUserDetails("siva@gmail.com")
    void shouldSaveSubmittedResources() {
        var text = "https://spring.io/blog Spring blog\nhttps://example.com";
        var result = mvc.post()
                .uri("/resources/submit")
                .with(csrf())
                .param("text", text)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.FOUND).hasRedirectedUrl("/home");
        assertThat(result).flash().containsKey("successMessage");

        var row = jdbcClient
                .sql("select source_id, source_type, external_id, raw_payload->>'text' as text,"
                        + " (raw_payload->>'submittedBy')::bigint as submitted_by, published_at from raw_messages")
                .query()
                .singleRow();
        assertThat(row.get("source_id")).isEqualTo("JAMWEB");
        assertThat(row.get("source_type")).isEqualTo("JAMWEB");
        assertThat(row.get("external_id")).isNotNull();
        assertThat(row.get("text")).isEqualTo(text);
        assertThat(row.get("submitted_by")).isEqualTo(2L);
        assertThat(row.get("published_at")).isNull();
    }

    @Test
    @WithUserDetails("siva@gmail.com")
    void shouldRejectBlankSubmission() {
        var result = mvc.post()
                .uri("/resources/submit")
                .with(csrf())
                .param("text", " ")
                .exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyText().contains("Resources text is required");
    }
}
