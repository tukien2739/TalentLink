package com.example.talentlink.repository;

import java.util.Optional;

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

    public int changeOwn(String email, ProfileVisibility current, ProfileVisibility next) {
        return jdbc.sql("""
                UPDATE profiles p JOIN users u ON u.id = p.user_id
                SET p.visibility = :next, p.updated_at = UTC_TIMESTAMP(6)
                WHERE u.email = :email AND u.role = 'CANDIDATE' AND p.visibility = :current
                """).param("email", email).param("current", current.name()).param("next", next.name()).update();
    }
}
