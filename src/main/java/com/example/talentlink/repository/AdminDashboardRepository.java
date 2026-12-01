package com.example.talentlink.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AdminDashboardRepository {

    private final JdbcClient jdbc;

    public AdminDashboardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CountByLabel> profiles() {
        return jdbc.sql("SELECT visibility AS label, COUNT(*) AS total FROM profiles GROUP BY visibility")
                .query(CountByLabel.class).list();
    }

    public List<CountByLabel> interviews() {
        return jdbc.sql("SELECT status AS label, COUNT(*) AS total FROM interview_requests GROUP BY status")
                .query(CountByLabel.class).list();
    }

    public List<CountByLabel> topSkills() {
        return jdbc.sql("""
                SELECT s.name AS label, COUNT(*) AS total
                FROM profile_skills ps JOIN skills s ON s.id = ps.skill_id
                GROUP BY s.id, s.name
                ORDER BY total DESC, s.name, s.id
                LIMIT 10
                """).query(CountByLabel.class).list();
    }

    public List<DailyCount> registrations(LocalDateTime fromUtc, LocalDateTime toUtc) {
        return jdbc.sql("""
                SELECT DATE(CONVERT_TZ(created_at, '+00:00', '+07:00')) AS day, COUNT(*) AS total
                FROM users
                WHERE role = 'CANDIDATE' AND created_at >= :fromUtc AND created_at < :toUtc
                GROUP BY day ORDER BY day
                """).param("fromUtc", fromUtc).param("toUtc", toUtc).query(DailyCount.class).list();
    }

    public record CountByLabel(String label, long total) {}

    public record DailyCount(LocalDate day, long total) {}
}
