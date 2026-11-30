ALTER TABLE interview_requests
    DROP CHECK ck_interview_requests_status,
    ADD COLUMN forwarded_at DATETIME(6) NULL,
    ADD COLUMN decline_reason VARCHAR(1000) NULL,
    ADD CONSTRAINT ck_interview_requests_status
        CHECK (status IN ('PENDING', 'FORWARDED', 'ACCEPTED', 'DECLINED', 'CANCELLED'));
