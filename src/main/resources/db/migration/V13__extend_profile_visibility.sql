ALTER TABLE profiles
    DROP CHECK ck_profiles_visibility,
    ADD CONSTRAINT ck_profiles_visibility CHECK (visibility IN ('PRIVATE', 'PENDING', 'PUBLIC', 'REJECTED'));
