package com.example.talentlink.repository;

import java.util.List;
import java.util.Set;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ShortlistRepository {

    private static final String OWNER = "u.email = :owner AND u.role = 'RECRUITER' AND NOT u.is_locked";
    private final JdbcClient jdbc;

    public ShortlistRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Set<Long> savedIds(String owner, List<Long> profileIds) {
        if (profileIds.isEmpty()) {
            return Set.of();
        }
        return jdbc.sql("""
                SELECT s.profile_id FROM shortlists s JOIN users u ON u.id = s.recruiter_user_id
                WHERE s.profile_id IN (:ids) AND
                """ + OWNER).param("owner", owner).param("ids", profileIds).query(Long.class).set();
    }

    public List<Entry> listOwn(String owner, long offset, int limit) {
        return jdbc.sql("""
                SELECT p.id AS profile_id,
                       CASE WHEN p.visibility = 'PUBLIC' THEN p.full_name END AS full_name,
                       s.note
                FROM shortlists s JOIN users u ON u.id = s.recruiter_user_id
                JOIN profiles p ON p.id = s.profile_id
                WHERE
                """ + OWNER + " ORDER BY s.created_at DESC, s.id DESC LIMIT :limit OFFSET :offset")
                .param("owner", owner).param("offset", offset).param("limit", limit).query(Entry.class).list();
    }

    public boolean add(String owner, long profileId, String note) {
        return jdbc.sql("""
                INSERT INTO shortlists (recruiter_user_id, profile_id, note, created_at)
                SELECT u.id, p.id, NULLIF(:note, ''), UTC_TIMESTAMP(6) FROM users u
                JOIN profiles p ON p.id = :profileId AND p.visibility = 'PUBLIC'
                JOIN users candidate ON candidate.id = p.user_id AND candidate.role = 'CANDIDATE'
                WHERE
                """ + OWNER).param("owner", owner).param("profileId", profileId)
                .param("note", note).update() == 1;
    }

    public boolean remove(String owner, long profileId) {
        return jdbc.sql("""
                DELETE s FROM shortlists s JOIN users u ON u.id = s.recruiter_user_id
                WHERE s.profile_id = :profileId AND
                """ + OWNER).param("owner", owner).param("profileId", profileId).update() == 1;
    }

    public record Entry(long profileId, String fullName, String note) {}
}
