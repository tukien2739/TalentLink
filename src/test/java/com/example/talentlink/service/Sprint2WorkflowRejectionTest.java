package com.example.talentlink.service;

import java.util.Optional;

import com.example.talentlink.dto.ProfileReviewForm;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.model.ProfileVisibility;
import com.example.talentlink.repository.InterviewRequestRepository;
import com.example.talentlink.repository.ProfileVisibilityRepository;
import com.example.talentlink.repository.StudentSkillRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class Sprint2WorkflowRejectionTest {

    private final NotificationService notifications = mock(NotificationService.class);
    private final InterviewRequestRepository requests = mock(InterviewRequestRepository.class);
    private final InterviewRequestService interviews = new InterviewRequestService(requests, notifications);

    @Test
    void aCancelledOrExpiredRequestCannotBeForwardedOrNotifyAStudent() {
        assertThrows(BusinessRuleException.class, () -> interviews.forward("admin@example.test", 7));
        verifyNoInteractions(notifications);
    }

    @Test
    void aStaleOrForeignStudentResponseCannotNotifyThePartner() {
        assertThrows(BusinessRuleException.class, () -> interviews.accept("student@example.test", 7));
        verifyNoInteractions(notifications);
    }

    @Test
    void withdrawalBeforeReviewCannotNotifyAStudentOfApproval() {
        var repository = mock(ProfileVisibilityRepository.class);
        var profiles = new ProfileVisibilityService(repository, mock(ProfileCompletionService.class),
                mock(StudentProfileService.class), mock(StudentEducationService.class),
                mock(StudentSkillRepository.class), notifications);
        when(repository.findActiveReviewer("admin@example.test")).thenReturn(Optional.of(1L));
        when(repository.lockForReview(7)).thenReturn(Optional.of(ProfileVisibility.PRIVATE));

        assertThrows(BusinessRuleException.class, () -> profiles.review("admin@example.test", 7,
                new ProfileReviewForm(ProfileReviewForm.Decision.APPROVED, null)));
        verifyNoInteractions(notifications);
    }
}
