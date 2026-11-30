package com.example.talentlink.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.dto.EducationForm;
import com.example.talentlink.dto.StudentProfileForm;
import com.example.talentlink.repository.CertificateRepository.Certificate;
import com.example.talentlink.repository.StudentProjectRepository.Project;
import com.example.talentlink.repository.StudentSkillRepository.RatedSkill;
import com.example.talentlink.service.StudentEducationService.Education;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

@Repository
public class CandidateSearchRepository {

    private final JdbcClient jdbc;

    public CandidateSearchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ProfileRow> recent(CandidateSearchForm filter, long offset, int limit) {
        return select(filter, " ORDER BY p.updated_at DESC, p.id DESC LIMIT :limit OFFSET :offset",
                Map.of("limit", limit, "offset", offset));
    }

    public List<ProfileRow> batch(CandidateSearchForm filter, long afterId, int limit) {
        return select(filter, " AND p.id > :afterId ORDER BY p.id LIMIT :limit",
                Map.of("afterId", afterId, "limit", limit));
    }

    private List<ProfileRow> select(CandidateSearchForm filter, String pageClause, Map<String, ?> pageParams) {
        var sql = new StringBuilder("""
                SELECT p.id, p.full_name, p.birth_date, p.phone, p.summary, p.desired_position,
                       p.preferred_location, p.updated_at
                FROM profiles p JOIN users u ON u.id = p.user_id
                WHERE p.visibility = 'PUBLIC' AND u.role = 'CANDIDATE'
                """);
        var params = new HashMap<String, Object>(pageParams);
        if (!filter.keyword().isEmpty()) {
            sql.append(" AND (p.full_name LIKE :keyword ESCAPE '!' OR p.desired_position LIKE :keyword ESCAPE '!')");
            params.put("keyword", contains(filter.keyword()));
        }
        if (!filter.location().isEmpty()) {
            sql.append(" AND p.preferred_location LIKE :location ESCAPE '!'");
            params.put("location", contains(filter.location()));
        }
        if (!filter.skills().isEmpty()) {
            sql.append("""
                     AND p.id IN (
                         SELECT ps.profile_id FROM profile_skills ps
                         WHERE ps.skill_id IN (:skills) AND ps.skill_level >= :minLevel
                         GROUP BY ps.profile_id HAVING COUNT(*) = :skillCount
                     )
                    """);
            params.put("skills", filter.skills());
            params.put("minLevel", filter.minLevel());
            params.put("skillCount", filter.skills().size());
        }
        return jdbc.sql(sql.append(pageClause).toString()).params(params)
                .query((row, number) -> new ProfileRow(row.getLong("id"),
                        new StudentProfileForm(row.getString("full_name"), row.getString("birth_date"),
                                row.getString("phone"), row.getString("summary"), row.getString("desired_position"),
                                row.getString("preferred_location")),
                        row.getObject("updated_at", LocalDateTime.class))).list();
    }

    private static String contains(String value) {
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    public CompletionRows completionRows(List<Long> ids) {
        return new CompletionRows(
                grouped("""
                        SELECT profile_id, id, institution, field_of_study, start_date, end_date, gpa
                        FROM educations WHERE profile_id IN (:ids)
                        """, ids, CandidateSearchRepository::education),
                grouped("""
                        SELECT ps.profile_id, s.id, s.name, s.category, ps.skill_level AS level
                        FROM profile_skills ps JOIN skills s ON s.id = ps.skill_id WHERE ps.profile_id IN (:ids)
                        """, ids, new DataClassRowMapper<>(RatedSkill.class)),
                grouped("""
                        SELECT profile_id, id, name, project_role, technologies, github_url, demo_url, description
                        FROM projects WHERE profile_id IN (:ids)
                        """, ids, new DataClassRowMapper<>(Project.class)),
                grouped("""
                        SELECT profile_id, id, name, issuer, issued_on, evidence_key, NULL AS email
                        FROM certificates WHERE profile_id IN (:ids)
                        """, ids, new DataClassRowMapper<>(Certificate.class)));
    }

    private static Education education(ResultSet row, int number) throws SQLException {
        var gpa = row.getBigDecimal("gpa");
        return new Education(row.getLong("id"), new EducationForm(row.getString("institution"),
                row.getString("field_of_study"), row.getString("start_date"), row.getString("end_date"),
                gpa == null ? null : gpa.stripTrailingZeros().toPlainString()));
    }

    private <T> Map<Long, List<T>> grouped(String sql, List<Long> ids, RowMapper<T> rowMapper) {
        return jdbc.sql(sql).param("ids", ids)
                .query((row, number) -> new OwnedRow<>(row.getLong("profile_id"), rowMapper.mapRow(row, number)))
                .list().stream().collect(groupingBy(OwnedRow::profileId, mapping(OwnedRow::value, toList())));
    }

    private record OwnedRow<T>(long profileId, T value) {}

    public record ProfileRow(long id, StudentProfileForm profile, LocalDateTime updatedAt) {}

    public record CompletionRows(Map<Long, List<Education>> educations, Map<Long, List<RatedSkill>> skills,
            Map<Long, List<Project>> projects, Map<Long, List<Certificate>> certificates) {}
}
