ALTER TABLE interview_requests
    ADD COLUMN job_title VARCHAR(150) NULL,
    ADD COLUMN meeting_mode VARCHAR(10) COLLATE utf8mb4_0900_as_cs NULL,
    ADD COLUMN active_profile_id BIGINT GENERATED ALWAYS AS (
        CASE WHEN job_title IS NOT NULL AND status IN ('PENDING', 'FORWARDED') THEN profile_id END
    ) STORED,
    ADD CONSTRAINT ck_interview_request_details CHECK (
        (job_title IS NULL AND meeting_mode IS NULL)
        OR (job_title IS NOT NULL AND meeting_mode IS NOT NULL AND meeting_mode IN ('ONLINE', 'OFFLINE'))
    ),
    ADD CONSTRAINT uq_interview_request_active UNIQUE (recruiter_user_id, active_profile_id);
