package com.example.talentlink.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.example.talentlink.model.InterviewStatus;
import com.example.talentlink.model.ProfileVisibility;
import com.example.talentlink.repository.AdminDashboardRepository;
import com.example.talentlink.repository.AdminDashboardRepository.CountByLabel;
import com.example.talentlink.repository.AdminDashboardRepository.DailyCount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDashboardService {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd/MM");
    private final AdminDashboardRepository statistics;

    public AdminDashboardService(AdminDashboardRepository statistics) {
        this.statistics = statistics;
    }

    @Transactional(readOnly = true)
    public List<Chart> charts() {
        return charts(LocalDate.now(VIETNAM));
    }

    List<Chart> charts(LocalDate today) {
        LocalDate from = today.minusDays(29);
        LocalDate end = today.plusDays(1);
        var byDay = statistics.registrations(
                from.atStartOfDay(VIETNAM).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
                end.atStartOfDay(VIETNAM).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime())
                .stream().collect(Collectors.toMap(DailyCount::day, DailyCount::total));
        return List.of(
                new Chart("Hồ sơ theo trạng thái", "bar",
                        statuses(statistics.profiles(), ProfileVisibility.values(), ProfileVisibility::label)),
                new Chart("10 kỹ năng phổ biến nhất", "horizontal", statistics.topSkills()),
                new Chart("Yêu cầu phỏng vấn theo trạng thái", "bar",
                        statuses(statistics.interviews(), InterviewStatus.values(), InterviewStatus::label)),
                new Chart("Sinh viên đăng ký trong 30 ngày", "line", from.datesUntil(end)
                        .map(day -> new CountByLabel(day.format(DAY_LABEL), byDay.getOrDefault(day, 0L))).toList()));
    }

    private static <T extends Enum<T>> List<CountByLabel> statuses(List<CountByLabel> rows, T[] states,
            Function<T, String> label) {
        var counts = rows.stream().collect(Collectors.toMap(CountByLabel::label, CountByLabel::total));
        return Arrays.stream(states)
                .map(state -> new CountByLabel(label.apply(state), counts.getOrDefault(state.name(), 0L))).toList();
    }

    public record Chart(String title, String type, List<CountByLabel> rows) {}
}
