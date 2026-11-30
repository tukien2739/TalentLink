package com.example.talentlink.service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.OptionalLong;

import com.example.talentlink.dto.InterviewRequestForm;
import com.example.talentlink.dto.InterviewRequestForm.MeetingMode;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.repository.InterviewRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InterviewRequestServiceTest {

    private static final String OWNER = "partner@example.test";
    private final InterviewRequestRepository repository = mock(InterviewRequestRepository.class);
    private final InterviewRequestService service = new InterviewRequestService(repository, mock(NotificationService.class));

    @Test
    void blankDeclineReasonDoesNotWrite() {
        assertThrows(BusinessRuleException.class, () -> service.decline("student@example.test", 1, "  "));
        verifyNoInteractions(repository);
    }

    @Test
    void responseRejectsStaleStateAndUsesTrimmedReason() {
        when(repository.respond("student@example.test", 1, false, "Bận lịch"))
                .thenReturn(true).thenReturn(false);
        service.decline("student@example.test", 1, "  Bận lịch ");
        assertThrows(BusinessRuleException.class, () -> service.decline("student@example.test", 1, "Bận lịch"));
    }

    @Test
    void convertsVietnameseLocalTimeToUtcAndBack() {
        var time = LocalDateTime.of(2034, 8, 5, 9, 30);
        var utc = InterviewRequestService.toUtc(time);
        assertEquals(LocalDateTime.of(2034, 8, 5, 2, 30), utc);
        assertEquals("05/08/2034 09:30", service.displayTime(utc));
    }

    @Test
    void ignoresElapsedProposedTimeBeforeWriting() {
        var form = new InterviewRequestForm("Java", MeetingMode.ONLINE, LocalDateTime.of(2000, 1, 1, 9, 0), "");
        assertThrows(BusinessRuleException.class, () -> service.request(OWNER, 1, form));
        verifyNoInteractions(repository);
    }

    @Test
    void duplicateConstraintGivesSameBusinessErrorAsAnExistingActiveRequest() {
        var time = LocalDateTime.of(2099, 1, 1, 9, 0);
        var form = new InterviewRequestForm("Java", MeetingMode.ONLINE, time, "");
        when(repository.add(OWNER, 1, form, InterviewRequestService.toUtc(time)))
                .thenReturn(OptionalLong.empty()).thenThrow(new DuplicateKeyException("duplicate"));
        when(repository.lockActivePartner(OWNER)).thenReturn(true);
        when(repository.lockPublicCandidateName(1)).thenReturn(Optional.of("Candidate"));

        var existing = assertThrows(BusinessRuleException.class, () -> service.request(OWNER, 1, form));
        var concurrent = assertThrows(BusinessRuleException.class, () -> service.request(OWNER, 1, form));
        assertEquals(existing.getMessage(), concurrent.getMessage());
    }
}
