package dev.sivalabs.jam.curation;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Each write commits in its own transaction, so none stays open during page fetches and AI calls.
 */
@Repository
class CandidateRepository {
    private final JdbcClient db;

    CandidateRepository(JdbcClient db) {
        this.db = db;
    }

    @Transactional(readOnly = true)
    public List<Candidate> findNew(int limit) {
        return db.sql("""
            select id,url,resource_type from resource_candidates
            where status='NEW' order by created_at,id limit ?
            """).param(limit).query(Candidate.class).list();
    }

    @Transactional(readOnly = true)
    public long count() {
        return db.sql("select count(*) from resource_candidates")
                .query(Long.class)
                .single();
    }

    @Transactional(readOnly = true)
    public List<CandidateListItem> findNewestFirst(int limit, long offset) {
        return db.sql("""
            select url,notes,status,category,resource_type,relevance_score,relevant,published_on,
                   current_date - published_on as age_days,created_at
            from resource_candidates
            order by created_at desc,id desc limit ? offset ?
            """).params(limit, offset).query(CandidateListItem.class).list();
    }

    /** Returns false if the candidate is no longer NEW. */
    @Transactional
    public boolean markProcessed(long id, String content) {
        return db.sql("""
            update resource_candidates set resource_content=?, status='PROCESSED',
            updated_at=current_timestamp, version=version+1 where id=? and status='NEW'
            """).params(content, id).update() > 0;
    }

    @Transactional
    public void saveEvaluation(long id, Evaluation evaluation) {
        db.sql("""
            update resource_candidates set category=?, relevant=?, relevance_score=?, published_on=?,
            status='EVALUATED', updated_at=current_timestamp, version=version+1 where id=?
            """)
                .params(
                        evaluation.category().name(),
                        evaluation.relevant(),
                        evaluation.relevanceScore(),
                        evaluation.publishedOn(),
                        id)
                .update();
        if (evaluation.qualifiesAsResource()) {
            db.sql("""
                insert into resources(resource_candidate_id,url,notes,category)
                select id,url,notes,category from resource_candidates where id=?
                """).param(id).update();
        }
    }

    @Transactional
    public void markFailed(long id, String expectedStatus) {
        db.sql("""
            update resource_candidates set status='EVALUATION_FAILED', updated_at=current_timestamp,
            version=version+1 where id=? and status=?
            """).params(id, expectedStatus).update();
    }
}
