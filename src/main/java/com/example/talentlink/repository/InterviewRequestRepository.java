package com.example.talentlink.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.talentlink.dto.InterviewRequestForm;
import com.example.talentlink.model.InterviewStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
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

    public boolean add(String owner, long profileId, InterviewRequestForm form, LocalDateTime proposedUtc) {
        return jdbc.sql("""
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
                .param("mode", form.meetingMode().name()).update() == 1;
    }

    public List<PartnerRequest> listOwn(String owner, long offset, int limit) {
        return jdbc.sql("""
                SELECT r.id, CASE WHEN p.visibility = 'PUBLIC' THEN p.full_name END AS candidate_name,
                       r.job_title, r.meeting_mode, r.scheduled_at, r.message, r.status
                FROM interview_requests r JOIN users recruiter ON recruiter.id = r.recruiter_user_id
                JOIN profiles p ON p.id = r.profile_id
                WHERE recruiter.email = :owner AND recruiter.role = 'RECRUITER' AND NOT recruiter.is_locked
                ORDER BY r.created_at DESC, r.id DESC LIMIT :limit OFFSET :offset
                """).param("owner", owner).param("offset", offset).param("limit", limit)
                .query(PartnerRequest.class).list();
    }

    public record PartnerRequest(long id, String candidateName, String jobTitle,
            InterviewRequestForm.MeetingMode meetingMode, LocalDateTime scheduledAt, String message,
            InterviewStatus status) {}
}
