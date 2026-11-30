package com.example.talentlink.service;

import java.util.List;
import java.util.Optional;

import com.example.talentlink.dto.SkillForm.Category;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.model.ProfileVisibility;
import com.example.talentlink.repository.ProfileVisibilityRepository;
import com.example.talentlink.repository.StudentSkillRepository;
import com.example.talentlink.repository.StudentSkillRepository.RatedSkill;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.example.talentlink.model.ProfileVisibility.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProfileVisibilityServiceTest {
    private static final String OWNER = "student@example.test";
    private final ProfileVisibilityRepository visibility = mock(ProfileVisibilityRepository.class);
    private final ProfileCompletionService completion = mock(ProfileCompletionService.class);
    private final StudentProfileService profiles = mock(StudentProfileService.class);
    private final StudentEducationService educations = mock(StudentEducationService.class);
    private final StudentSkillRepository skills = mock(StudentSkillRepository.class);
    private final ProfileVisibilityService service =
            new ProfileVisibilityService(visibility, completion, profiles, educations, skills);

    @ParameterizedTest
    @CsvSource({"PRIVATE,true", "REJECTED,true", "PENDING,false", "PUBLIC,false"})
    void submitStateMatrix(ProfileVisibility current, boolean allowed) {
        prepare(current, 60, rated(1), rated(2), rated(3));
        checkTransition(allowed, () -> service.submit(OWNER), current, PENDING);
    }

    @ParameterizedTest
    @CsvSource({"PRIVATE,false", "REJECTED,true", "PENDING,true", "PUBLIC,true"})
    void withdrawStateMatrix(ProfileVisibility current, boolean allowed) {
        when(visibility.lockOwn(OWNER)).thenReturn(Optional.of(current));
        checkTransition(allowed, () -> service.withdraw(OWNER), current, PRIVATE);
    }

    @ParameterizedTest
    @CsvSource({"59,3", "60,2", "59,2"})
    void rejectsWhenEitherRequirementIsMissing(int percentage, int distinctSkills) {
        prepare(PRIVATE, percentage, rated(1), rated(2), rated(distinctSkills));
        checkTransition(false, () -> service.submit(OWNER), PRIVATE, PENDING);
    }

    @Test
    void ignoresInvalidSkills() {
        var invalid = new RatedSkill(3, "Invalid level", Category.LANGUAGE, 0);
        prepare(PRIVATE, 60, rated(1), rated(2), invalid);
        when(completion.isValidSkill(invalid)).thenReturn(false);
        checkTransition(false, () -> service.submit(OWNER), PRIVATE, PENDING);
    }

    @Test
    void rejectsWhenPrincipalHasNoCandidateProfile() {
        assertThrows(ResourceNotFoundException.class, () -> service.submit(OWNER));
        verify(visibility, never()).changeOwn(any(), any(), any());
    }

    @Test
    void rejectsASecondSubmitAfterSuccessfulTransition() {
        prepare(PRIVATE, 60, rated(1), rated(2), rated(3));
        when(visibility.lockOwn(OWNER)).thenReturn(Optional.of(PRIVATE), Optional.of(PENDING));
        when(visibility.changeOwn(OWNER, PRIVATE, PENDING)).thenReturn(1);
        service.submit(OWNER);
        assertThrows(BusinessRuleException.class, () -> service.submit(OWNER));
        verify(visibility).changeOwn(OWNER, PRIVATE, PENDING);
    }

    @Test
    void rejectsWhenGuardedUpdateChangesNoRows() {
        when(visibility.lockOwn(OWNER)).thenReturn(Optional.of(PUBLIC));
        assertThrows(BusinessRuleException.class, () -> service.withdraw(OWNER));
    }

    private void prepare(ProfileVisibility current, int percentage, RatedSkill... rated) {
        when(visibility.lockOwn(OWNER)).thenReturn(Optional.of(current));
        when(skills.findOwn(OWNER)).thenReturn(List.of(rated));
        when(completion.forOwner(eq(OWNER), any(), any(), any()))
                .thenReturn(new ProfileCompletionService.Completion(percentage, List.of()));
        when(completion.isValidSkill(any())).thenReturn(true);
    }

    private void checkTransition(boolean allowed, Runnable action, ProfileVisibility current, ProfileVisibility next) {
        if (allowed) {
            when(visibility.changeOwn(OWNER, current, next)).thenReturn(1);
            assertDoesNotThrow(action::run);
            verify(visibility).changeOwn(OWNER, current, next);
        } else {
            assertThrows(BusinessRuleException.class, action::run);
            verify(visibility, never()).changeOwn(any(), any(), any());
        }
    }

    private RatedSkill rated(long id) {
        return new RatedSkill(id, "Skill " + id, Category.LANGUAGE, 3);
    }
}
