package com.example.talentlink.service;

import java.util.Optional;

import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.repository.ProfilePreviewRepository;
import com.example.talentlink.repository.ProfilePreviewRepository.Candidate;
import com.example.talentlink.repository.StudentProjectRepository;
import com.example.talentlink.repository.StudentSkillRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProfilePublicViewServiceTest {

    private final ProfilePreviewRepository previews = mock(ProfilePreviewRepository.class);
    private final StudentEducationService educations = mock(StudentEducationService.class);
    private final StudentSkillRepository skills = mock(StudentSkillRepository.class);
    private final StudentProjectRepository projects = mock(StudentProjectRepository.class);
    private final ProfilePreviewService service = new ProfilePreviewService(previews, educations, skills, projects);

    @Test
    void recordsTheViewerAndReusesPreview() {
        when(previews.lockPublicOwner(11)).thenReturn(Optional.of("candidate@example.test"));
        when(previews.recordPartnerView(11, "partner@example.test")).thenReturn(1);
        when(previews.findOwnCandidate("candidate@example.test")).thenReturn(Optional.of(
                new Candidate(11, "Candidate", null, null, null, null, null, false)));

        assertEquals(11, service.viewPublic(11, "partner@example.test").candidate().id());

        var checks = inOrder(previews);
        checks.verify(previews).lockPublicOwner(11);
        checks.verify(previews).recordPartnerView(11, "partner@example.test");
        checks.verify(previews).findOwnCandidate("candidate@example.test");
    }

    @Test
    void unavailableProfileDoesNotLoadSectionsOrRecordView() {
        assertThrows(ResourceNotFoundException.class, () -> service.viewPublic(11, "partner@example.test"));
        var checks = inOrder(previews);
        checks.verify(previews).lockPublicOwner(11);
        checks.verifyNoMoreInteractions();
        verifyNoInteractions(educations, skills, projects);
    }

    @Test
    void inactiveOrWrongRoleViewerCannotLoadSections() {
        when(previews.lockPublicOwner(11)).thenReturn(Optional.of("candidate@example.test"));
        assertThrows(AccessDeniedException.class, () -> service.viewPublic(11, "candidate@example.test"));
        verifyNoInteractions(educations, skills, projects);
    }
}
