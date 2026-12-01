package com.example.talentlink.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.example.talentlink.repository.AdminDashboardRepository;
import com.example.talentlink.repository.AdminDashboardRepository.CountByLabel;
import com.example.talentlink.repository.AdminDashboardRepository.DailyCount;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminDashboardServiceTest {

    @Test
    void completesMissingStatusesAndDaysAndUsesVietnameseCalendarBoundaries() {
        var repository = mock(AdminDashboardRepository.class);
        var service = new AdminDashboardService(repository);
        var today = LocalDate.of(2026, 12, 1);
        var top = List.of(new CountByLabel("Java", 3));
        when(repository.registrations(LocalDateTime.of(2026, 11, 1, 17, 0),
                LocalDateTime.of(2026, 12, 1, 17, 0))).thenReturn(List.of(new DailyCount(today, 2)));
        when(repository.profiles()).thenReturn(List.of(new CountByLabel("PENDING", 4)));
        when(repository.interviews()).thenReturn(List.of(new CountByLabel("ACCEPTED", 5)));
        when(repository.topSkills()).thenReturn(top);

        var charts = service.charts(today);

        assertEquals(List.of(0L, 4L, 0L, 0L), charts.get(0).rows().stream().map(CountByLabel::total).toList());
        assertEquals(top, charts.get(1).rows());
        assertEquals(List.of(0L, 0L, 5L, 0L, 0L),
                charts.get(2).rows().stream().map(CountByLabel::total).toList());
        var dates = charts.get(3).rows();
        assertEquals(30, dates.size());
        assertEquals(new CountByLabel("02/11", 0), dates.get(0));
        assertEquals(new CountByLabel("01/12", 2), dates.get(29));
    }
}
