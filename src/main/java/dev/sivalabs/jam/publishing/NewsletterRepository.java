package dev.sivalabs.jam.publishing;

import java.util.Collection;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Callers that write must lock the edition first, see {@link EditionRepository#lockUnpublished(long)}. */
@Repository
class NewsletterRepository {
    private final JdbcClient db;

    NewsletterRepository(JdbcClient db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public Optional<Newsletter> find(long editionId) {
        return db.sql("select content,version from newsletters where edition_id=?")
                .param(editionId)
                .query(Newsletter.class)
                .optional();
    }

    @Transactional(readOnly = true)
    public ResourceChanges findResourceChanges(long editionId) {
        var added = db.sql("""
            select r.url from resources r
            where r.edition_id=:id and not exists (
                select 1 from newsletter_resources n where n.edition_id=:id and n.resource_id=r.id)
            order by r.created_at desc,r.id desc
            """).param("id", editionId).query(String.class).list();
        var removed = db.sql("""
            select r.url from newsletter_resources n join resources r on r.id=n.resource_id
            where n.edition_id=:id and r.edition_id is distinct from n.edition_id
            order by r.created_at desc,r.id desc
            """).param("id", editionId).query(String.class).list();
        return new ResourceChanges(added, removed);
    }

    /** Creates or replaces the text and remembers the resources it was generated from. */
    @Transactional
    public void saveGenerated(long editionId, String content, Collection<Long> resourceIds) {
        db.sql("""
            insert into newsletters(edition_id,content) values(?,?)
            on conflict (edition_id) do update set content=excluded.content, version=newsletters.version+1,
            updated_at=current_timestamp
            """).params(editionId, content).update();
        db.sql("delete from newsletter_resources where edition_id=?")
                .param(editionId)
                .update();
        db.sql("""
            insert into newsletter_resources(edition_id,resource_id)
            select :editionId,id from resources where id in (:resourceIds)
            """)
                .param("editionId", editionId)
                .param("resourceIds", resourceIds)
                .update();
    }

    /** Returns false if the draft no longer has that version. */
    @Transactional
    public boolean update(long editionId, String content, long version) {
        return db.sql("""
            update newsletters set content=?, version=version+1, updated_at=current_timestamp
            where edition_id=? and version=?
            """).params(content, editionId, version).update() > 0;
    }
}
