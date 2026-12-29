package dev.sivalabs.jam.publishing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import dev.sivalabs.jam.BaseIT;
import dev.sivalabs.jam.publishing.GeneratedNewsletter.Entry;
import dev.sivalabs.jam.shared.ai.AiChatService;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;

@Sql("/test-data.sql")
@WithUserDetails("admin@gmail.com")
class NewsletterTests extends BaseIT {
    private static final String WARNING = "Resources have changed since this draft was generated";

    @Autowired
    private JdbcClient db;

    @Autowired
    private TransactionTemplate tx;

    @Autowired
    private EditionService editionService;

    @Autowired
    private NewsletterService newsletterService;

    @MockitoBean
    private AiChatService ai;

    private long id;

    /** Resources 1 to 4, of which 1 to 3 are in the edition. Odd ones are Java news, even ones are AI. */
    @BeforeEach
    void createEdition() {
        tx.executeWithoutResult(status -> {
            db.sql("""
                insert into raw_messages(id,source_id,source_type,external_id,raw_payload,content_payload,discovered_at)
                values(1,'1','JAMWEB','1','{}','{}',now())
                """).update();
            db.sql("""
                insert into resource_candidates(id,raw_message_id,url,resource_type,status,resource_content)
                select n,1,'https://example.org/r'||n||'/','ARTICLE','EVALUATED','Page '||n from generate_series(1,4) n
                """).update();
            db.sql("""
                insert into resources(id,resource_candidate_id,url,category,created_at) overriding system value
                select n,n,'https://example.org/r'||n||'/',case when n%2=0 then 'AI' else 'JAVA_NEWS' end,
                       timestamp '2026-12-01' + n * interval '1 minute'
                from generate_series(1,4) n
                """).update();
        });
        id = editionService.create(2027, 1).orElseThrow();
        editionService.addResources(id, List.of(1L, 2L, 3L));
        aiReturns(newsletter(1, 2, 3));
    }

    @Test
    void generatesDraft() {
        assertThat(get("")).bodyText().contains("Generate Draft").doesNotContain("Preview");

        assertThat(generate(null))
                .hasRedirectedUrl("/admin/editions/" + id + "/draft")
                .flash()
                .containsEntry("successMessage", "Newsletter draft generated");

        assertThat(content()).isEqualTo("""
                # Java Annotated Monthly – January 2027

                Welcome

                ## Java news

                - [Title 3](https://example.org/r3/) – Summary 3
                - [Title 1](https://example.org/r1/) – Summary 1

                ## AI

                - [Title 2](https://example.org/r2/) – Summary 2

                ---

                Goodbye
                """);
        assertThat(get("/draft"))
                .hasStatusOk()
                .bodyText()
                .contains("[Title 3](https://example.org/r3/)", "Regenerate the draft?", "including your manual edits")
                .doesNotContain(WARNING);
        assertThat(get("")).bodyText().contains("Edit Draft", "Preview").doesNotContain("Generate Draft", WARNING);
    }

    @Test
    void doesNotGenerateWithoutResources() {
        for (long resourceId = 1; resourceId <= 3; resourceId++) {
            editionService.removeResource(id, resourceId);
        }
        assertThat(get("")).bodyText().doesNotContain("Generate Draft");
        assertThat(generate(null))
                .flash()
                .containsEntry("errorMessage", "Add at least one resource before generating a draft");
        verifyNoInteractions(ai);
    }

    static Stream<GeneratedNewsletter> invalidNewsletters() {
        return Stream.of(
                null,
                new GeneratedNewsletter("Welcome", null, "Goodbye"),
                new GeneratedNewsletter(" ", newsletter(1, 2, 3).entries(), "Goodbye"),
                new GeneratedNewsletter(
                        "See [this](https://evil.example/)", newsletter(1, 2, 3).entries(), "Goodbye"),
                new GeneratedNewsletter("Welcome", newsletter(1, 2, 3).entries(), "![x](https://evil.example/x.png)"),
                newsletter(1, 2),
                newsletter(1, 2, 3, 3),
                newsletter(1, 2, 3, 4));
    }

    @ParameterizedTest
    @MethodSource("invalidNewsletters")
    void rejectsInvalidAiOutput(GeneratedNewsletter invalid) {
        aiReturns(invalid);
        assertGenerationFails(null);
        assertThat(newsletterService.find(id)).isEmpty();

        aiReturns(newsletter(1, 2, 3));
        generate(null);
        save("Edited", 1);
        aiReturns(invalid);
        assertGenerationFails(2L);
        assertThat(content()).isEqualTo("Edited");
    }

    @Test
    void keepsDraftWhenAiFails() {
        generate(null);
        when(ai.chat(anyString(), anyString(), eq(GeneratedNewsletter.class)))
                .thenThrow(new IllegalStateException("unavailable"));
        assertGenerationFails(1L);
        assertThat(content()).contains("Title 1");
    }

    @Test
    void regeneratesWholeDraft() {
        generate(null);
        save("Edited", 1);
        assertThat(generate(1L)).flash().containsKey("errorMessage");
        assertThat(generate(null)).flash().containsKey("errorMessage");
        assertThat(content()).isEqualTo("Edited");

        assertThat(generate(2L)).flash().containsKey("successMessage");
        assertThat(content()).contains("Title 1").doesNotContain("Edited");
    }

    @Test
    void discardsGeneratedTextIfDraftWasEditedMeanwhile() {
        generate(null);
        duringGeneration(() -> newsletterService.saveDraft(id, "Edited meanwhile", 1));
        assertThat(generate(1L))
                .flash()
                .hasEntrySatisfying(
                        "errorMessage", message -> assertThat((String) message).contains("discarded"));
        assertThat(content()).isEqualTo("Edited meanwhile");
    }

    @Test
    void discardsGeneratedTextIfEditionWasPublishedMeanwhile() {
        generate(null);
        save("Final", 1);
        duringGeneration(() -> newsletterService.publish(id, 2L, List.of(1L, 2L, 3L)));
        assertThat(generate(2L)).flash().containsKey("errorMessage");
        assertThat(content()).isEqualTo("Final");
    }

    @Test
    void savesAndPreviewsEdits() {
        generate(null);
        assertThat(save("# Hello\r\n\r\n<script>alert(1)</script>", 1))
                .hasRedirectedUrl("/admin/editions/" + id + "/draft")
                .flash()
                .containsEntry("successMessage", "Newsletter draft saved");
        assertThat(content()).isEqualTo("# Hello\n\n<script>alert(1)</script>");
        assertThat(get("/draft/preview"))
                .hasStatusOk()
                .bodyText()
                .contains("<h1>Hello</h1>", "&lt;script&gt;alert(1)", "Publish this newsletter?", "Publishing is final")
                .doesNotContain("<script>alert(1)", "The draft is out of date");
    }

    @Test
    void rejectsBlankDraft() {
        generate(null);
        assertThat(save(" \n", 1)).hasStatusOk().bodyText().contains("Newsletter text is required");
        assertThat(content()).contains("Title 1");
    }

    @Test
    void refusesToOverwriteAnotherEdit() {
        generate(null);
        save("First", 1);
        assertThat(save("Second", 1))
                .hasStatusOk()
                .bodyText()
                .contains("The draft was changed after you opened it", "Second", "Open Current Draft");
        assertThat(content()).isEqualTo("First");
    }

    @Test
    void warnsAboutChangedResources() {
        generate(null);
        editionService.addResources(id, List.of(4L));
        editionService.removeResource(id, 1);
        save("Edited", 1);

        for (var path : List.of("", "/draft", "/draft/preview")) {
            assertThat(get(path))
                    .bodyText()
                    .containsSubsequence(
                            WARNING,
                            "Added:",
                            "<li>https://example.org/r4/</li>",
                            "Removed:",
                            "<li>https://example.org/r1/");
        }
        assertThat(get("/draft/preview")).bodyText().contains("The draft is out of date");

        editionService.addResources(id, List.of(1L));
        editionService.removeResource(id, 4);
        assertThat(get("/draft")).bodyText().doesNotContain(WARNING);

        editionService.addResources(id, List.of(4L));
        aiReturns(newsletter(1, 2, 3, 4));
        generate(2L);
        assertThat(get("/draft")).bodyText().doesNotContain(WARNING);
    }

    @Test
    void publishesOutdatedDraftAndLocksIt() throws Exception {
        generate(null);
        save("# Söme news", 1);
        editionService.addResources(id, List.of(4L));
        assertThat(get("/newsletter")).hasStatus(404);
        assertThat(get("/newsletter/download")).hasStatus(404);

        assertThat(publish("2", "1,2,3,4"))
                .hasRedirectedUrl("/admin/editions/" + id + "/newsletter")
                .flash()
                .containsEntry("successMessage", "Newsletter published");

        assertThat(statuses()).containsOnly("PUBLISHED").hasSize(5);
        assertThat(get("/newsletter"))
                .hasStatusOk()
                .bodyText()
                .contains("<h1>Söme news</h1>", "/newsletter/download\"")
                .doesNotContain(WARNING, "Publish this newsletter?");
        var download = get("/newsletter/download");
        assertThat(download)
                .hasStatusOk()
                .hasHeader("Content-Disposition", "attachment; filename=\"java-annotated-monthly-2027-01.md\"")
                .hasHeader("Content-Type", "text/markdown;charset=UTF-8");
        assertThat(download.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo("# Söme news");
        assertThat(get("")).bodyText().contains("View Newsletter").doesNotContain("Edit Draft", ">Remove<");
        assertThat(mvc.get().uri("/admin/resources")).bodyText().doesNotContain("January 2027");

        assertThat(save("Changed", 2)).hasStatusOk().bodyText().contains("already published", "Changed");
        assertThat(generate(2L)).flash().containsKey("errorMessage");
        assertThat(publish("2", "1,2,3,4")).flash().containsKey("errorMessage");
        assertThat(post("/resources/1/remove").exchange()).flash().containsKey("errorMessage");
        assertThat(mvc.post()
                        .uri("/admin/resources/add-to-edition")
                        .with(csrf())
                        .param("editionId", String.valueOf(id))
                        .param("resourceIds", "1"))
                .flash()
                .containsEntry("errorMessage", "This edition is already published and cannot be changed");
        assertThat(get("/draft")).hasStatus(404);
        assertThat(content()).isEqualTo("# Söme news");
        assertThat(statuses()).containsOnly("PUBLISHED").hasSize(5);
    }

    @Test
    void refusesToPublishUnconfirmedState() {
        assertThat(publish("1", "1,2,3")).flash().containsEntry("errorMessage", "Generate a draft before publishing");
        generate(null);
        var changed = "The draft or the resources have changed. Review the edition again before publishing";
        assertThat(publish("2", "1,2,3")).flash().containsEntry("errorMessage", changed);
        assertThat(publish("1", "1,2")).flash().containsEntry("errorMessage", changed);
        assertThat(post("/publish").exchange()).flash().containsEntry("errorMessage", changed);

        for (long resourceId = 1; resourceId <= 3; resourceId++) {
            editionService.removeResource(id, resourceId);
        }
        assertThat(get("/draft/preview")).bodyText().doesNotContain("Publish this newsletter?");
        assertThat(publish("1", ""))
                .flash()
                .containsEntry("errorMessage", "Add at least one resource before publishing");
        assertThat(statuses()).doesNotContain("PUBLISHED");
    }

    @Test
    void missingNewslettersAreNotFound() {
        assertThat(get("/draft")).hasStatus(404);
        assertThat(get("/draft/preview")).hasStatus(404);
        id += 1000;
        for (var path : List.of("/draft", "/draft/preview", "/newsletter", "/newsletter/download")) {
            assertThat(get(path)).hasStatus(404);
        }
        assertThat(generate(null)).hasStatus(404);
        assertThat(publish("1", "1")).hasStatus(404);
    }

    @Test
    @WithUserDetails("siva@gmail.com")
    void requiresAdmin() {
        for (var path : List.of("/draft", "/draft/preview", "/newsletter", "/newsletter/download")) {
            assertThat(get(path)).hasStatus(403);
        }
        assertThat(generate(null)).hasStatus(403);
        assertThat(save("x", 1)).hasStatus(403);
        assertThat(publish("1", "1")).hasStatus(403);
    }

    @Test
    @WithAnonymousUser
    void sendsAnonymousUserToLogin() {
        for (var result : List.of(get("/draft"), get("/newsletter/download"), generate(null), publish("1", "1"))) {
            assertThat(result).hasStatus3xxRedirection().redirectedUrl().endsWith("/login");
        }
    }

    private static GeneratedNewsletter newsletter(long... resourceIds) {
        var entries = Arrays.stream(resourceIds)
                .mapToObj(n -> new Entry(n, "Title " + n, "Summary\n" + n))
                .toList();
        return new GeneratedNewsletter("Welcome", entries, "Goodbye");
    }

    private void aiReturns(GeneratedNewsletter newsletter) {
        when(ai.chat(anyString(), anyString(), eq(GeneratedNewsletter.class))).thenReturn(newsletter);
    }

    private void duringGeneration(Runnable action) {
        when(ai.chat(anyString(), anyString(), any())).thenAnswer(invocation -> {
            action.run();
            return newsletter(1, 2, 3);
        });
    }

    private void assertGenerationFails(Long version) {
        assertThat(generate(version))
                .hasRedirectedUrl("/admin/editions/" + id)
                .flash()
                .containsEntry("errorMessage", "The newsletter draft could not be generated. Please try again");
    }

    private String content() {
        return newsletterService.find(id).orElseThrow().newsletter().content();
    }

    private List<String> statuses() {
        return db.sql("select status from jam_editions union all select status from resources")
                .query(String.class)
                .list();
    }

    private MvcTestResult get(String path) {
        return mvc.get().uri("/admin/editions/" + id + path).exchange();
    }

    private MockMvcTester.MockMvcRequestBuilder post(String path) {
        return mvc.post().uri("/admin/editions/" + id + path).with(csrf());
    }

    private MvcTestResult generate(Long version) {
        var request = post("/draft/generate");
        if (version != null) {
            request.param("version", version.toString());
        }
        return request.exchange();
    }

    private MvcTestResult save(String content, long version) {
        return post("/draft")
                .param("content", content)
                .param("version", String.valueOf(version))
                .exchange();
    }

    private MvcTestResult publish(String version, String resourceIds) {
        return post("/publish")
                .param("version", version)
                .param("resourceIds", resourceIds)
                .exchange();
    }
}
