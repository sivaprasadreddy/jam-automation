package dev.sivalabs.jam.curation;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class ResourceRepository {
    private final JdbcClient db;

    ResourceRepository(JdbcClient db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public long count() {
        return db.sql("select count(*) from resources").query(Long.class).single();
    }

    @Transactional(readOnly = true)
    public List<ResourceListItem> findNewestFirst(int limit, long offset) {
        return db.sql("""
            select r.url,r.notes,r.status,r.category,c.relevance_score,c.relevant,c.published_on,
                   current_date - c.published_on as age_days,r.created_at
            from resources r join resource_candidates c on c.id=r.resource_candidate_id
            order by r.created_at desc,r.id desc limit ? offset ?
            """).params(limit, offset).query(ResourceListItem.class).list();
    }
}
