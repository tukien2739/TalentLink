package com.example.talentlink.repository;

import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import com.example.talentlink.dto.InterviewRequestForm;
import com.example.talentlink.model.InterviewStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class InterviewRequestRepository {

    private final JdbcClient jdbc;

    public InterviewRequestRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> publicCandidateName(long profileId) {
        return publicCandidateName(profileId, false);
    }

    public Optional<String> lockPublicCandidateName(long profileId) {
        return publicCandidateName(profileId, true);
    }

    private Optional<String> publicCandidateName(long profileId, boolean lock) {
        return jdbc.sql("""
                SELECT p.full_name FROM profiles p JOIN users u ON u.id = p.user_id
                WHERE p.id = :profileId AND p.visibility = 'PUBLIC' AND u.role = 'CANDIDATE'
                """ + (lock ? " FOR SHARE OF p" : ""))
                .param("profileId", profileId).query(String.class).optional();
    }

    public boolean lockActivePartner(String owner) {
        return jdbc.sql("""
                SELECT id FROM users WHERE email = :owner AND role = 'RECRUITER' AND NOT is_locked FOR UPDATE
                """).param("owner", owner).query(Long.class).optional().isPresent();
    }

    public OptionalLong add(String owner, long profileId, InterviewRequestForm form, LocalDateTime proposedUtc) {
        var key = new GeneratedKeyHolder();
        int inserted = jdbc.sql("""
                INSERT INTO interview_requests (recruiter_user_id, profile_id, status, message, scheduled_at,
                                                created_at, updated_at, job_title, meeting_mode)
                SELECT recruiter.id, p.id, 'PENDING', NULLIF(:message, ''), :scheduled,
                       UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), :jobTitle, :mode
                FROM users recruiter JOIN profiles p ON p.id = :profileId AND p.visibility = 'PUBLIC'
                JOIN users candidate ON candidate.id = p.user_id AND candidate.role = 'CANDIDATE'
                WHERE recruiter.email = :owner AND recruiter.role = 'RECRUITER' AND NOT recruiter.is_locked
                  AND NOT EXISTS (
                      SELECT 1 FROM interview_requests r
                      WHERE r.recruiter_user_id = recruiter.id AND r.profile_id = p.id
                        AND r.status IN ('PENDING', 'FORWARDED')
                  )
                """).param("owner", owner).param("profileId", profileId).param("message", form.message())
                .param("scheduled", proposedUtc).param("jobTitle", form.jobTitle())
                .param("mode", form.meetingMode().name()).update(key, "id");
        if (inserted == 0) {
            return OptionalLong.empty();
        }
        Number id = key.getKey();
        if (id == null) {
            throw new IllegalStateException("Không đọc được ID yêu cầu phỏng vấn vừa tạo.");
        }
        return OptionalLong.of(id.longValue());
    }

    public List<PartnerRequest> listOwn(String owner, Long requestId, long offset, int limit) {
        return jdbc.sql("""
                SELECT r.id, CASE WHEN p.visibility = 'PUBLIC' THEN p.full_name END AS candidate_name,
                       r.job_title, r.meeting_mode, r.scheduled_at, r.message, r.status, r.decline_reason
                FROM interview_requests r JOIN users recruiter ON recruiter.id = r.recruiter_user_id
                JOIN profiles p ON p.id = r.profile_id
                WHERE recruiter.email = :owner AND recruiter.role = 'RECRUITER' AND NOT recruiter.is_locked
                  AND (:requestId IS NULL OR r.id = :requestId)
                ORDER BY r.created_at DESC, r.id DESC LIMIT :limit OFFSET :offset
                """).param("owner", owner).param("requestId", requestId, Types.BIGINT)
                .param("offset", offset).param("limit", limit).query(PartnerRequest.class).list();
    }

    private static final String WORKFLOW_ROWS = """
            SELECT r.id, p.full_name AS candidate_name, c.name AS company_name, r.job_title,
                   r.meeting_mode, r.scheduled_at, r.message, r.status, r.decline_reason
            FROM interview_requests r JOIN profiles p ON p.id = r.profile_id
            JOIN users recruiter ON recruiter.id = r.recruiter_user_id
            LEFT JOIN companies c ON c.id = recruiter.company_id
            """;
    private static final String WORKFLOW_FILTER = """
             AND (:requestId IS NULL OR r.id = :requestId)
             ORDER BY r.created_at DESC, r.id DESC LIMIT :limit OFFSET :offset
            """;

    public List<WorkflowRequest> listForAdmin(String admin, Long requestId, long offset, int limit) {
        return jdbc.sql(WORKFLOW_ROWS + """
                JOIN users actor ON actor.email = :actor AND actor.role = 'ADMIN' AND NOT actor.is_locked
                WHERE 1 = 1
                """ + WORKFLOW_FILTER).param("actor", admin).param("requestId", requestId, Types.BIGINT)
                .param("offset", offset).param("limit", limit)
                .query(WorkflowRequest.class).list();
    }

    public List<WorkflowRequest> listForStudent(String student, Long requestId, long offset, int limit) {
        return jdbc.sql(WORKFLOW_ROWS + """
                JOIN users actor ON actor.id = p.user_id AND actor.email = :actor
                  AND actor.role = 'CANDIDATE' AND NOT actor.is_locked
                WHERE r.forwarded_at IS NOT NULL
                """ + WORKFLOW_FILTER).param("actor", student).param("requestId", requestId, Types.BIGINT)
                .param("offset", offset).param("limit", limit)
                .query(WorkflowRequest.class).list();
    }

    public boolean forward(String admin, long id) {
        return jdbc.sql("""
                UPDATE interview_requests r
                JOIN users actor ON actor.email = :actor AND actor.role = 'ADMIN' AND NOT actor.is_locked
                SET r.status = 'FORWARDED', r.forwarded_at = UTC_TIMESTAMP(6), r.updated_at = UTC_TIMESTAMP(6)
                WHERE r.id = :id AND r.status = 'PENDING' AND r.scheduled_at > UTC_TIMESTAMP(6)
                """).param("actor", admin).param("id", id).update() == 1;
    }

    public boolean cancel(String admin, long id) {
        return jdbc.sql("""
                UPDATE interview_requests r
                JOIN users actor ON actor.email = :actor AND actor.role = 'ADMIN' AND NOT actor.is_locked
                SET r.status = 'CANCELLED', r.updated_at = UTC_TIMESTAMP(6)
                WHERE r.id = :id AND r.status IN ('PENDING', 'FORWARDED', 'ACCEPTED')
                """).param("actor", admin).param("id", id).update() == 1;
    }

    public boolean respond(String student, long id, boolean accepted, String reason) {
        return jdbc.sql("""
                UPDATE interview_requests r JOIN profiles p ON p.id = r.profile_id
                JOIN users actor ON actor.id = p.user_id AND actor.email = :actor
                  AND actor.role = 'CANDIDATE' AND NOT actor.is_locked
                SET r.status = :status, r.decline_reason = NULLIF(:reason, ''), r.updated_at = UTC_TIMESTAMP(6)
                WHERE r.id = :id AND r.status = 'FORWARDED' AND r.forwarded_at IS NOT NULL
                  AND (:accepted = FALSE OR r.scheduled_at > UTC_TIMESTAMP(6))
                """).param("actor", student).param("id", id).param("accepted", accepted)
                .param("status", accepted ? InterviewStatus.ACCEPTED.name() : InterviewStatus.DECLINED.name())
                .param("reason", reason).update() == 1;
    }

    public record WorkflowRequest(long id, String candidateName, String companyName, String jobTitle,
            InterviewRequestForm.MeetingMode meetingMode, LocalDateTime scheduledAt, String message,
            InterviewStatus status, String declineReason) {}

    public record PartnerRequest(long id, String candidateName, String jobTitle,
            InterviewRequestForm.MeetingMode meetingMode, LocalDateTime scheduledAt, String message,
            InterviewStatus status, String declineReason) {}
}
