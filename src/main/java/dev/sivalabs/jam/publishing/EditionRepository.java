package dev.sivalabs.jam.publishing;

import dev.sivalabs.jam.shared.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
class EditionRepository {
    private static final String SELECT_EDITIONS = """
            select e.id,e.edition_month,e.status,e.created_at,
                   (select count(*) from resources r where r.edition_id=e.id) as resource_count
            from jam_editions e
            """;

    private final JdbcClient db;

    EditionRepository(JdbcClient db) {
        this.db = db;
    }

    /** Returns empty if an edition already exists for the month. */
    @Transactional
    public Optional<Long> create(LocalDate editionMonth) {
        return db.sql("""
            insert into jam_editions(edition_month) values(?)
            on conflict (edition_month) do nothing returning id
            """).param(editionMonth).query(Long.class).optional();
    }

    @Transactional(readOnly = true)
    public long count() {
        return db.sql("select count(*) from jam_editions").query(Long.class).single();
    }

    @Transactional(readOnly = true)
    public List<Edition> findNewestFirst(int limit, long offset) {
        return db.sql(SELECT_EDITIONS + "order by e.edition_month desc limit ? offset ?")
                .params(limit, offset)
                .query(Edition.class)
                .list();
    }

    @Transactional(readOnly = true)
    public List<Edition> findUnpublishedNewestFirst() {
        return db.sql(SELECT_EDITIONS + "where e.status='DRAFT' order by e.edition_month desc")
                .query(Edition.class)
                .list();
    }

    @Transactional(readOnly = true)
    public Optional<Edition> findById(long id) {
        return db.sql(SELECT_EDITIONS + "where e.id=?")
                .param(id)
                .query(Edition.class)
                .optional();
    }

    /**
     * Locks the edition until the transaction ends, so that changes to its resources and newsletter wait for each other.
     * Fails if the edition does not exist or is published, because a published edition cannot change.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockUnpublished(long id) {
        var status = db.sql("select status from jam_editions where id=? for update")
                .param(id)
                .query(String.class)
                .optional()
                .orElseThrow(() -> new ResourceNotFoundException("JAM Edition not found with id: " + id));
        if (status.equals("PUBLISHED")) {
            throw new EditionActionException("This edition is already published and cannot be changed");
        }
    }

    @Transactional
    public void markPublished(long id) {
        db.sql("update jam_editions set status='PUBLISHED' where id=?")
                .param(id)
                .update();
    }
}
