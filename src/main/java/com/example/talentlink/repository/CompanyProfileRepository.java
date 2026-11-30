package com.example.talentlink.repository;

import java.util.Optional;

import com.example.talentlink.dto.CompanyProfileForm;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CompanyProfileRepository {

    private static final String OWN_COMPANY = """
            FROM companies c JOIN users u ON u.company_id = c.id
            WHERE u.email = :email AND u.role = 'RECRUITER' AND u.is_locked = FALSE
            """;

    private final JdbcClient jdbc;

    public CompanyProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Company> findOwn(String email) {
        return jdbc.sql("""
                SELECT c.name, c.industry, c.company_size, c.address, c.website_url, c.description, c.logo_key
                """ + OWN_COMPANY).param("email", email)
                .query((row, index) -> new Company(new CompanyProfileForm(row.getString("name"),
                        row.getString("industry"), row.getString("company_size"), row.getString("address"),
                        row.getString("website_url"), row.getString("description")), row.getString("logo_key")))
                .optional();
    }

    public Optional<LogoReference> lockOwnLogo(String email, boolean exclusive) {
        return jdbc.sql("SELECT c.logo_key " + OWN_COMPANY + (exclusive ? " FOR UPDATE" : " FOR SHARE"))
                .param("email", email)
                .query((row, index) -> new LogoReference(row.getString(1)))
                .optional();
    }

    public int updateOwn(String email, CompanyProfileForm form, String newLogoKey) {
        return jdbc.sql("""
                UPDATE companies c JOIN users u ON u.company_id = c.id
                SET c.name = :name, c.industry = :industry, c.company_size = :companySize,
                    c.address = :address, c.website_url = :websiteUrl, c.description = :description,
                    c.logo_key = COALESCE(:newLogoKey, c.logo_key)
                WHERE u.email = :email AND u.role = 'RECRUITER' AND u.is_locked = FALSE
                """)
                .param("email", email).param("name", form.name()).param("industry", form.industry())
                .param("companySize", form.companySize()).param("address", form.address())
                .param("websiteUrl", form.websiteUrl()).param("description", form.description())
                .param("newLogoKey", newLogoKey).update();
    }

    public record Company(CompanyProfileForm form, String logoKey) {}
    public record LogoReference(String key) {}
}
