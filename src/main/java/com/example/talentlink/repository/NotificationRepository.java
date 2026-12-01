package com.example.talentlink.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.talentlink.model.NotificationEvent;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    private static final String SELECT_OWN = """
            SELECT n.id, n.type, n.title, n.body, n.read_at, n.reference_id
            FROM notifications n JOIN users u ON u.id = n.user_id
            WHERE u.email = :owner AND NOT u.is_locked
            """;
    private static final String INSERT = """
            INSERT INTO notifications (user_id, type, title, body, created_at, reference_id)
            SELECT recipient.id, :type, :title, :body, UTC_TIMESTAMP(6), :referenceId
            """;
    private final JdbcClient jdbc;

    public NotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Notice> listOwn(String owner, long offset, int limit) {
        return jdbc.sql(SELECT_OWN + " ORDER BY n.created_at DESC, n.id DESC LIMIT :limit OFFSET :offset")
                .param("owner", owner).param("offset", offset).param("limit", limit).query(Notice.class).list();
    }

    public Optional<Notice> findOwn(String owner, long id) {
        return jdbc.sql(SELECT_OWN + " AND n.id = :id")
                .param("owner", owner).param("id", id).query(Notice.class).optional();
    }

    public long countUnread(String owner) {
        return jdbc.sql("""
                SELECT COUNT(*) FROM notifications n JOIN users u ON u.id = n.user_id
                WHERE u.email = :owner AND NOT u.is_locked AND n.read_at IS NULL
                """).param("owner", owner).query(Long.class).single();
    }

    public void markRead(String owner, long id) {
        mark(owner, " AND n.id = :id").param("id", id).update();
    }

    public void markAllRead(String owner) {
        mark(owner, "").update();
    }

    private JdbcClient.StatementSpec mark(String owner, String extra) {
        return jdbc.sql("""
                UPDATE notifications n JOIN users u ON u.id = n.user_id SET n.read_at = UTC_TIMESTAMP(6)
                WHERE u.email = :owner AND NOT u.is_locked AND n.read_at IS NULL
                """ + extra).param("owner", owner);
    }

    public void forCandidate(long profileId, NotificationEvent event) {
        insert("""
                FROM profiles p JOIN users recipient ON recipient.id = p.user_id
                WHERE p.id = :referenceId AND recipient.role = 'CANDIDATE'
                """, profileId, event);
    }

    public void forAdmins(long requestId, NotificationEvent event) {
        insert(" FROM users recipient WHERE recipient.role = 'ADMIN' AND NOT recipient.is_locked", requestId, event);
    }

    public void forInterviewStudent(long requestId, NotificationEvent event) {
        insert("""
                FROM interview_requests r JOIN profiles p ON p.id = r.profile_id
                JOIN users recipient ON recipient.id = p.user_id
                WHERE r.id = :referenceId AND recipient.role = 'CANDIDATE'
                """, requestId, event);
    }

    public void forInterviewPartner(long requestId, NotificationEvent event) {
        insert("""
                FROM interview_requests r JOIN users recipient ON recipient.id = r.recruiter_user_id
                WHERE r.id = :referenceId AND recipient.role = 'RECRUITER'
                """, requestId, event);
    }

    public List<String> interviewRecipients(long requestId, NotificationEvent event) {
        return jdbc.sql("""
                SELECT DISTINCT u.email FROM notifications n JOIN users u ON u.id = n.user_id
                WHERE n.reference_id = :id AND n.type = :type AND NOT u.is_locked
                """).param("id", requestId).param("type", event.name()).query(String.class).list();
    }

    private void insert(String recipients, long refId, NotificationEvent event) {
        jdbc.sql(INSERT + recipients).param("referenceId", refId).param("type", event.name())
                .param("title", event.title()).param("body", event.body()).update();
    }

    public record Notice(long id, String type, String title, String body, LocalDateTime readAt, Long referenceId) {}
}
