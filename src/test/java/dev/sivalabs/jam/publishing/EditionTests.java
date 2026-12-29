package dev.sivalabs.jam.publishing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import dev.sivalabs.jam.BaseIT;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;

@Sql("/test-data.sql")
@WithUserDetails("admin@gmail.com")
class EditionTests extends BaseIT {
    private static final String JANUARY_TITLE = "Java Annotated Monthly – January 2027";

    @Autowired
    private JdbcClient db;

    @Autowired
    private TransactionTemplate tx;

    @Autowired
    private EditionRepository editions;

    @Autowired
    private EditionService editionService;

    /** Resources 1 to 21, where 21 is the newest. Odd ones are Java news, even ones are AI. */
    @BeforeEach
    void createResources() {
        tx.executeWithoutResult(status -> {
            db.sql("""
                insert into raw_messages(id,source_id,source_type,external_id,raw_payload,content_payload,discovered_at)
                values(1,'1','JAMWEB','1','{}','{}',now())
                """).update();
            db.sql("""
                insert into resource_candidates(id,raw_message_id,url,resource_type,status)
                select n,1,'https://example.org/r'||n||'/','ARTICLE','EVALUATED' from generate_series(1,21) n
                """).update();
            db.sql("""
                insert into resources(id,resource_candidate_id,url,category,created_at) overriding system value
                select n,n,'https://example.org/r'||n||'/',case when n%2=0 then 'AI' else 'JAVA_NEWS' end,
                       timestamp '2026-12-01' + n * interval '1 minute'
                from generate_series(1,21) n
                """).update();
        });
    }

    @Test
    void createsAndShowsEdition() {
        assertThat(mvc.get().uri("/admin/editions/new")).hasStatusOk();
        var result = create("1", "2027");
        long id = db.sql("select id from jam_editions").query(Long.class).single();
        assertThat(result)
                .hasRedirectedUrl("/admin/editions/" + id)
                .flash()
                .containsEntry("successMessage", "JAM Edition created successfully");
        assertThat(mvc.get().uri("/admin/editions/" + id))
                .hasStatusOk()
                .bodyText()
                .contains(JANUARY_TITLE, "DRAFT", "This edition has no resources yet.");
    }

    @Test
    void allowsPastMonths() {
        assertThat(create("2", "2015")).hasStatus3xxRedirection();
        assertThat(mvc.get().uri("/admin/editions")).bodyText().contains("Java Annotated Monthly – February 2015");
    }

    @Test
    void rejectsDuplicateMonth() {
        create("1", "2027");
        assertThat(create("1", "2027"))
                .hasStatusOk()
                .bodyText()
                .contains("An edition already exists for this month and year");
        assertThat(editions.count()).isEqualTo(1);
    }

    @Test
    void rejectsMissingOrInvalidMonthAndYear() {
        assertThat(create("", "")).hasStatusOk().bodyText().contains("Month is required", "Year is required");
        assertThat(create("13", "27"))
                .hasStatusOk()
                .bodyText()
                .contains("Month must be between 1 and 12", "Year must have four digits");
        assertThat(create("x", "y"))
                .hasStatusOk()
                .bodyText()
                .contains("Month must be a number between 1 and 12", "Year must be a four-digit number");
        assertThat(editions.count()).isZero();
    }

    @Test
    void listsEditionsNewestMonthFirst() {
        assertThat(mvc.get().uri("/admin/editions"))
                .bodyText()
                .contains("No JAM Editions yet.", "href=\"/admin/editions/new\"");
        for (int month = 1; month <= 12; month++) {
            edition(2025, month);
            edition(2026, month);
        }
        long id = edition(2027, 1);
        editionService.addResources(id, List.of(1L, 2L, 3L));

        var firstPage = mvc.get().uri("/admin/editions").exchange();
        assertThat(firstPage)
                .bodyText()
                .containsSubsequence(
                        JANUARY_TITLE, "DRAFT", "<td>3</td>", LocalDate.now().getYear() + "-")
                .containsSubsequence("January 2027", "December 2026", "January 2026", "June 2025")
                .contains("href=\"/admin/editions/" + id + "\"", "Page 1 of 2")
                .doesNotContain("May 2025");
        assertThat(mvc.get().uri("/admin/editions?page=2")).bodyText().contains("May 2025", "January 2025");
    }

    @Test
    void addsResourcesToEdition() {
        long older = edition(2026, 12);
        long id = edition(2027, 1);
        assertThat(mvc.get().uri("/admin/resources"))
                .bodyText()
                .containsSubsequence("Select All", JANUARY_TITLE, "December 2026", "name=\"resourceIds\"")
                .contains("value=\"" + older + "\"", "example.org/r21/", "Page 1 of 2");

        assertThat(add(id, 1, 21, 20, 18, 19))
                .hasRedirectedUrl("/admin/resources?page=1")
                .flash()
                .containsEntry("successMessage", "4 added to " + JANUARY_TITLE);

        assertThat(mvc.get().uri("/admin/resources"))
                .bodyText()
                .contains("example.org/r17/", "Page 1 of 1")
                .doesNotContain("example.org/r18/", "example.org/r19/", "example.org/r20/", "example.org/r21/");
        assertThat(mvc.get().uri("/admin/editions/" + id))
                .bodyText()
                .containsSubsequence(
                        "<h2>Java news</h2>", "href=\"https://example.org/r21/", "href=\"https://example.org/r19/")
                .containsSubsequence(
                        "<h2>AI</h2>", "href=\"https://example.org/r20/", "href=\"https://example.org/r18/")
                .doesNotContain("Kotlin corner");
        assertThat(pendingCount()).isEqualTo(21);
    }

    @Test
    void returnsToNearestPageWhenLastPageBecomesEmpty() {
        long id = edition(2027, 1);
        assertThat(add(id, 2, 1)).hasRedirectedUrl("/admin/resources?page=2");
        assertThat(mvc.get().uri("/admin/resources?page=2")).bodyText().contains("Page 1 of 1", "example.org/r21/");
    }

    @Test
    void skipsUnavailableResources() {
        long first = edition(2026, 12);
        long second = edition(2027, 1);
        add(first, 1, 1, 2);

        assertThat(add(second, 1, 1, 2, 3, 4, 5))
                .flash()
                .containsEntry(
                        "successMessage",
                        "3 added to " + JANUARY_TITLE + ", 2 skipped because they are no longer available");
        assertThat(resourcesIn(first)).containsExactly(1L, 2L);
        assertThat(resourcesIn(second)).containsExactly(3L, 4L, 5L);

        assertThat(add(second, 1, 1, 999))
                .flash()
                .containsEntry(
                        "errorMessage",
                        "0 added to " + JANUARY_TITLE + ", 2 skipped because they are no longer available");
        assertThat(resourcesIn(first)).containsExactly(1L, 2L);
    }

    @Test
    void rejectsIncompleteOrUnknownSelection() {
        long id = edition(2027, 1);
        assertThat(add(id, 1)).flash().containsEntry("errorMessage", "Select at least one resource");
        assertThat(mvc.post()
                        .uri("/admin/resources/add-to-edition")
                        .with(csrf())
                        .param("resourceIds", "1")
                        .param("editionId", ""))
                .flash()
                .containsEntry("errorMessage", "Select a JAM Edition");
        assertThat(add(id + 1000, 1, 1))
                .flash()
                .containsEntry("errorMessage", "The selected JAM Edition does not exist");
        assertThat(db.sql("select count(*) from resources where edition_id is not null")
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void linksToCreateScreenWithoutEditions() {
        assertThat(mvc.get().uri("/admin/resources"))
                .bodyText()
                .contains("href=\"/admin/editions/new\"", "example.org/r21/")
                .doesNotContain("Select All", "name=\"editionId\"", "name=\"resourceIds\"");
    }

    @Test
    void removesResourceFromEdition() {
        long first = edition(2026, 12);
        long second = edition(2027, 1);
        add(first, 1, 21);

        assertThat(remove(first, 21))
                .hasRedirectedUrl("/admin/editions/" + first)
                .flash()
                .containsEntry("successMessage", "Resource removed from this edition");
        assertThat(mvc.get().uri("/admin/resources"))
                .bodyText()
                .containsSubsequence("href=\"https://example.org/r21/", "href=\"https://example.org/r20/");
        assertThat(pendingCount()).isEqualTo(21);

        add(second, 1, 21);
        assertThat(remove(first, 21))
                .flash()
                .containsEntry("errorMessage", "The resource is no longer in this edition");
        assertThat(resourcesIn(second)).containsExactly(21L);
    }

    @Test
    void concurrentRequestsAddResourceToOneEdition() throws Exception {
        long first = edition(2026, 12);
        long second = edition(2027, 1);
        var ids = List.of(1L, 2L, 3L, 4L, 5L);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var one = executor.submit(() -> {
                start.await();
                return editionService.addResources(first, ids);
            });
            var two = executor.submit(() -> {
                start.await();
                return editionService.addResources(second, ids.reversed());
            });
            start.countDown();
            assertThat(one.get().added() + two.get().added()).isEqualTo(5);
            assertThat(one.get().skipped() + two.get().skipped()).isEqualTo(5);
        }
        assertThat(resourcesIn(first).size() + resourcesIn(second).size()).isEqualTo(5);
    }

    @Test
    void unknownEditionIsNotFound() {
        assertThat(mvc.get().uri("/admin/editions/999999"))
                .hasStatus(404)
                .bodyText()
                .contains("Page Not Found");
    }

    @Test
    void showsMenuItemToAdmin() {
        assertThat(mvc.get().uri("/home")).bodyText().contains("JAM Editions", "href=\"/admin/editions\"");
    }

    @Test
    @WithUserDetails("siva@gmail.com")
    void requiresAdmin() {
        long id = edition(2027, 1);
        assertThat(mvc.get().uri("/admin/editions")).hasStatus(403);
        assertThat(mvc.get().uri("/admin/editions/new")).hasStatus(403);
        assertThat(mvc.get().uri("/admin/editions/" + id)).hasStatus(403);
        assertThat(create("2", "2027")).hasStatus(403);
        assertThat(add(id, 1, 1)).hasStatus(403);
        assertThat(remove(id, 1)).hasStatus(403);
        assertThat(mvc.get().uri("/home")).bodyText().doesNotContain("JAM Editions");
    }

    @Test
    @WithAnonymousUser
    void sendsAnonymousUserToLogin() {
        assertThat(mvc.get().uri("/admin/editions"))
                .hasStatus3xxRedirection()
                .redirectedUrl()
                .endsWith("/login");
        assertThat(create("1", "2027"))
                .hasStatus3xxRedirection()
                .redirectedUrl()
                .endsWith("/login");
    }

    private long edition(int year, int month) {
        return editionService.create(year, month).orElseThrow();
    }

    private MvcTestResult create(String month, String year) {
        return mvc.post()
                .uri("/admin/editions")
                .with(csrf())
                .param("month", month)
                .param("year", year)
                .exchange();
    }

    private MvcTestResult add(long editionId, int page, long... resourceIds) {
        var request = mvc.post()
                .uri("/admin/resources/add-to-edition")
                .with(csrf())
                .param("editionId", String.valueOf(editionId))
                .param("page", String.valueOf(page));
        for (long id : resourceIds) {
            request.param("resourceIds", String.valueOf(id));
        }
        return request.exchange();
    }

    private MvcTestResult remove(long editionId, long resourceId) {
        return mvc.post()
                .uri("/admin/editions/{id}/resources/{resourceId}/remove", editionId, resourceId)
                .with(csrf())
                .exchange();
    }

    private List<Long> resourcesIn(long editionId) {
        return db.sql("select id from resources where edition_id=? order by id")
                .param(editionId)
                .query(Long.class)
                .list();
    }

    private long pendingCount() {
        return db.sql("select count(*) from resources where status='PENDING'")
                .query(Long.class)
                .single();
    }
}
