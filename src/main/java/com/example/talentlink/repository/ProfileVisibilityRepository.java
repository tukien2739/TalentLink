package com.example.talentlink.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.talentlink.dto.ProfileReviewForm.Decision;

import com.example.talentlink.model.ProfileVisibility;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProfileVisibilityRepository {

    private static final String OWNER = """
            FROM profiles p JOIN users u ON u.id = p.user_id
            WHERE u.email = :email AND u.role = 'CANDIDATE'
            """;

    private final JdbcClient jdbc;

    public ProfileVisibilityRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ProfileVisibility> findOwn(String email) {
        return read(email, false);
    }

    public Optional<ProfileVisibility> lockOwn(String email) {
        return read(email, true);
    }

    private Optional<ProfileVisibility> read(String email, boolean lock) {
        return jdbc.sql("SELECT p.visibility " + OWNER + (lock ? " FOR UPDATE" : ""))
                .param("email", email)
                .query((row, index) -> ProfileVisibility.valueOf(row.getString("visibility")))
                .optional();
    }

    public List<PendingReview> pendingReviews(long offset, int limit) {
        return jdbc.sql("""
                SELECT id, full_name, desired_position, updated_at
                FROM profiles WHERE visibility = 'PENDING'
                ORDER BY updated_at, id LIMIT :limit OFFSET :offset
                """).param("limit", limit).param("offset", offset).query(PendingReview.class).list();
    }

    public Optional<String> findPendingEmail(long profileId) {
        return jdbc.sql("""
                SELECT u.email FROM profiles p JOIN users u ON u.id = p.user_id
                WHERE p.id = :profileId AND p.visibility = 'PENDING' AND u.role = 'CANDIDATE'
                """).param("profileId", profileId).query(String.class).optional();
    }

    public Optional<ProfileVisibility> lockForReview(long profileId) {
        return jdbc.sql("SELECT visibility FROM profiles WHERE id = :profileId FOR UPDATE")
                .param("profileId", profileId)
                .query((row, index) -> ProfileVisibility.valueOf(row.getString("visibility"))).optional();
    }

    public Optional<Long> findActiveReviewer(String email) {
        return jdbc.sql("SELECT id FROM users WHERE email = :email AND role = 'ADMIN' AND NOT is_locked")
                .param("email", email).query(Long.class).optional();
    }

    public int changePending(long profileId, ProfileVisibility next) {
        return jdbc.sql("""
                UPDATE profiles SET visibility = :next, updated_at = UTC_TIMESTAMP(6)
                WHERE id = :profileId AND visibility = 'PENDING'
                """).param("profileId", profileId).param("next", next.name()).update();
    }

    public int recordReview(long profileId, long reviewerId, Decision decision, String reason) {
        return jdbc.sql("""
                INSERT INTO profile_reviews (profile_id, reviewer_user_id, decision, note, reviewed_at)
                VALUES (:profileId, :reviewerId, :decision, NULLIF(:reason, ''), UTC_TIMESTAMP(6))
                """).param("profileId", profileId).param("reviewerId", reviewerId)
                .param("decision", decision.name()).param("reason", reason).update();
    }

    public Optional<String> findOwnRejectionReason(String email) {
        return jdbc.sql("""
                SELECT COALESCE(r.note, '') FROM profiles p JOIN users u ON u.id = p.user_id
                JOIN profile_reviews r ON r.profile_id = p.id AND r.decision = 'REJECTED'
                WHERE u.email = :email AND u.role = 'CANDIDATE' AND p.visibility = 'REJECTED'
                ORDER BY r.reviewed_at DESC, r.id DESC LIMIT 1
                """).param("email", email).query(String.class).optional().filter(reason -> !reason.isBlank());
    }

    public record PendingReview(long id, String fullName, String desiredPosition, LocalDateTime updatedAt) {
    }

    public int changeOwn(String email, ProfileVisibility current, ProfileVisibility next) {
        return jdbc.sql("""
                UPDATE profiles p JOIN users u ON u.id = p.user_id
                SET p.visibility = :next, p.updated_at = UTC_TIMESTAMP(6)
                WHERE u.email = :email AND u.role = 'CANDIDATE' AND p.visibility = :current
                """).param("email", email).param("current", current.name()).param("next", next.name()).update();
    }
}
