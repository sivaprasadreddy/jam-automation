package dev.sivalabs.jam.publishing;

import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class ResourceRepository {
    private static final String SELECT_RESOURCES = """
            select r.id,r.url,r.notes,r.status,r.category,c.relevance_score,c.relevant,c.published_on,
                   current_date - c.published_on as age_days,r.created_at
            from resources r join resource_candidates c on c.id=r.resource_candidate_id
            """;

    private final JdbcClient db;

    ResourceRepository(JdbcClient db) {
        this.db = db;
    }

    /** Counts the resources that are not in an edition. */
    @Transactional(readOnly = true)
    public long count() {
        return db.sql("select count(*) from resources where edition_id is null")
                .query(Long.class)
                .single();
    }

    /** Finds the resources that are not in an edition. */
    @Transactional(readOnly = true)
    public List<ResourceListItem> findNewestFirst(int limit, long offset) {
        return db.sql(SELECT_RESOURCES + """
            where r.edition_id is null
            order by r.created_at desc,r.id desc limit ? offset ?
            """)
                .params(limit, offset)
                .query(ResourceListItem.class)
                .list();
    }

    @Transactional(readOnly = true)
    public List<ResourceListItem> findByEdition(long editionId) {
        return db.sql(SELECT_RESOURCES + "where r.edition_id=? order by r.created_at desc,r.id desc")
                .param(editionId)
                .query(ResourceListItem.class)
                .list();
    }

    @Transactional(readOnly = true)
    public List<Long> findIdsByEdition(long editionId) {
        return db.sql("select id from resources where edition_id=? order by id")
                .param(editionId)
                .query(Long.class)
                .list();
    }

    /** Finds the resources of an edition with the page content that was fetched for them. */
    @Transactional(readOnly = true)
    public List<NewsletterSource> findNewsletterSources(long editionId) {
        return db.sql("""
            select r.id,r.url,r.notes,r.category,c.resource_content as page_content
            from resources r join resource_candidates c on c.id=r.resource_candidate_id
            where r.edition_id=? order by r.created_at desc,r.id desc
            """).param(editionId).query(NewsletterSource.class).list();
    }

    @Transactional
    public void markPublished(long editionId) {
        db.sql("update resources set status='PUBLISHED' where edition_id=?")
                .param(editionId)
                .update();
    }

    /**
     * Adds the resources that are not in an edition yet and returns how many there were.
     * Rows are locked in id order, so that overlapping requests wait for each other instead of deadlocking.
     */
    @Transactional
    public int addToEdition(long editionId, Collection<Long> resourceIds) {
        return db.sql("""
            update resources set edition_id=:editionId
            where edition_id is null and id in (
                select id from resources where id in (:resourceIds) and edition_id is null order by id for update)
            """)
                .param("editionId", editionId)
                .param("resourceIds", resourceIds)
                .update();
    }

    /** Returns false if the resource is not in that edition. */
    @Transactional
    public boolean removeFromEdition(long editionId, long resourceId) {
        return db.sql("update resources set edition_id=null where id=? and edition_id=?")
                        .params(resourceId, editionId)
                        .update()
                > 0;
    }
}
