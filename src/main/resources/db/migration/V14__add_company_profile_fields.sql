ALTER TABLE companies
    ADD COLUMN industry VARCHAR(200) NULL,
    ADD COLUMN company_size VARCHAR(100) NULL,
    ADD COLUMN address VARCHAR(500) NULL,
    ADD COLUMN description TEXT NULL,
    ADD COLUMN logo_key VARCHAR(40) NULL,
    ADD CONSTRAINT uq_companies_logo_key UNIQUE (logo_key);
