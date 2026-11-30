package com.example.talentlink.service;

import java.util.ArrayList;
import java.util.List;

import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.model.ProfileVisibility;
import com.example.talentlink.repository.ProfileVisibilityRepository;
import com.example.talentlink.repository.StudentSkillRepository;
import com.example.talentlink.repository.StudentSkillRepository.RatedSkill;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileVisibilityService {

    private static final int MIN_COMPLETION = 60;
    private static final int MIN_SKILLS = 3;

    private final ProfileVisibilityRepository visibility;
    private final ProfileCompletionService completion;
    private final StudentProfileService profiles;
    private final StudentEducationService educations;
    private final StudentSkillRepository skills;

    public ProfileVisibilityService(ProfileVisibilityRepository visibility, ProfileCompletionService completion,
            StudentProfileService profiles, StudentEducationService educations, StudentSkillRepository skills) {
        this.visibility = visibility;
        this.completion = completion;
        this.profiles = profiles;
        this.educations = educations;
        this.skills = skills;
    }

    public SubmissionStatus status(String email, int percentage, List<RatedSkill> ratedSkills) {
        ProfileVisibility current = visibility.findOwn(email).orElseThrow(this::missingProfile);
        return new SubmissionStatus(current, canSubmitFrom(current), canWithdrawFrom(current),
                missingRequirements(percentage, ratedSkills));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void submit(String email) {
        ProfileVisibility current = visibility.lockOwn(email).orElseThrow(this::missingProfile);
        if (!canSubmitFrom(current)) {
            throw new BusinessRuleException("Trạng thái hiện tại không cho phép gửi duyệt.");
        }

        var ratedSkills = skills.findOwn(email);
        int percentage = completion.forOwner(email, profiles.findOwnProfile(email),
                educations.listOwn(email), ratedSkills).percentage();
        List<String> missing = missingRequirements(percentage, ratedSkills);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException(String.join(" ", missing));
        }
        change(email, current, ProfileVisibility.PENDING);
    }

    @Transactional
    public void withdraw(String email) {
        ProfileVisibility current = visibility.lockOwn(email).orElseThrow(this::missingProfile);
        if (!canWithdrawFrom(current)) {
            throw new BusinessRuleException("Hồ sơ đã ở trạng thái Riêng tư.");
        }
        change(email, current, ProfileVisibility.PRIVATE);
    }

    private static boolean canSubmitFrom(ProfileVisibility current) {
        return current == ProfileVisibility.PRIVATE || current == ProfileVisibility.REJECTED;
    }

    private static boolean canWithdrawFrom(ProfileVisibility current) {
        return current != ProfileVisibility.PRIVATE;
    }

    private List<String> missingRequirements(int percentage, List<RatedSkill> ratedSkills) {
        List<String> missing = new ArrayList<>();
        if (percentage < MIN_COMPLETION) {
            missing.add("Mức hoàn thiện hồ sơ cần đạt ít nhất " + MIN_COMPLETION + "%.");
        }
        long count = ratedSkills.stream().filter(completion::isValidSkill).map(RatedSkill::id).distinct().count();
        if (count < MIN_SKILLS) {
            missing.add("Cần ít nhất " + MIN_SKILLS + " kỹ năng hợp lệ khác nhau. Hiện có " + count + ".");
        }
        return List.copyOf(missing);
    }

    private void change(String email, ProfileVisibility current, ProfileVisibility next) {
        if (visibility.changeOwn(email, current, next) != 1) {
            throw new BusinessRuleException("Trạng thái hồ sơ đã thay đổi. Vui lòng thử lại.");
        }
    }

    private ResourceNotFoundException missingProfile() {
        return new ResourceNotFoundException("Không tìm thấy hồ sơ sinh viên.");
    }

    public record SubmissionStatus(ProfileVisibility visibility, boolean showSubmit, boolean showWithdraw,
            List<String> missingRequirements) {
        public boolean canSubmit() {
            return showSubmit && missingRequirements.isEmpty();
        }
    }
}
