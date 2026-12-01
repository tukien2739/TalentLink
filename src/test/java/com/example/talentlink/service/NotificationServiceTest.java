package com.example.talentlink.service;

import java.util.Optional;

import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.repository.NotificationRepository;
import com.example.talentlink.repository.NotificationRepository.Notice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private static final String OWNER = "owner@example.test";
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final NotificationService service = new NotificationService(repository, mock(org.springframework.context.ApplicationEventPublisher.class));

    @ParameterizedTest
    @CsvSource({
        "PROFILE_APPROVED, /me/profile#publication",
        "PROFILE_REJECTED, /me/profile#publication",
        "INTERVIEW_NEW, /admin/interviews?requestId=7",
        "INTERVIEW_FORWARDED, /me/interviews?requestId=7",
        "INTERVIEW_ACCEPTED, /partner/interviews?requestId=7",
        "INTERVIEW_DECLINED, /partner/interviews?requestId=7",
        "LEGACY, /notifications"
    })
    void usesOnlyKnownDestinationsAndMarksOwnedNotice(String type, String destination) {
        when(repository.findOwn(OWNER, 1)).thenReturn(Optional.of(new Notice(1, type, "Title", "Body", null, 7L)));

        assertEquals(destination, service.openFor(OWNER, 1));

        verify(repository).markRead(OWNER, 1);
    }

    @Test
    void hidesForeignNotificationAndDoesNotMutateIt() {
        assertThrows(ResourceNotFoundException.class, () -> service.openFor(OWNER, 1));
        verify(repository, never()).markRead(OWNER, 1);
    }

    @Test
    void legacyNotificationWithoutReferenceStaysInInbox() {
        when(repository.findOwn(OWNER, 1)).thenReturn(Optional.of(
                new Notice(1, "INTERVIEW_NEW", "Legacy", "Body", null, null)));
        assertEquals("/notifications", service.openFor(OWNER, 1));
        verify(repository).markRead(OWNER, 1);
    }
}
