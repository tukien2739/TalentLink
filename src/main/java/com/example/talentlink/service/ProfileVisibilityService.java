package com.example.talentlink.service;

import java.util.ArrayList;
import java.util.List;

import com.example.talentlink.dto.ProfileReviewForm;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.model.ProfileVisibility;
import com.example.talentlink.repository.ProfileVisibilityRepository;
import com.example.talentlink.repository.ProfileVisibilityRepository.PendingReview;
import com.example.talentlink.repository.StudentSkillRepository;
import com.example.talentlink.repository.StudentSkillRepository.RatedSkill;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileVisibilityService {

    private static final int MIN_COMPLETION = 60;
    private static final int MIN_SKILLS = 3;
    private static final int REVIEW_PAGE_SIZE = 10;

    private final ProfileVisibilityRepository visibility;
    private final ProfileCompletionService completion;
    private final StudentProfileService profiles;
    private final StudentEducationService educations;
    private final StudentSkillRepository skills;
    private final NotificationService notifications;

    public ProfileVisibilityService(ProfileVisibilityRepository visibility, ProfileCompletionService completion,
            StudentProfileService profiles, StudentEducationService educations, StudentSkillRepository skills,
            NotificationService notifications) {
        this.visibility = visibility;
        this.completion = completion;
        this.profiles = profiles;
        this.educations = educations;
        this.skills = skills;
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public SubmissionStatus status(String email, int percentage, List<RatedSkill> ratedSkills) {
        ProfileVisibility current = visibility.findOwn(email).orElseThrow(this::missingProfile);
        return new SubmissionStatus(current, canSubmitFrom(current), canWithdrawFrom(current),
                missingRequirements(percentage, ratedSkills),
                current == ProfileVisibility.REJECTED ? visibility.findOwnRejectionReason(email).orElse(null) : null);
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

    public ReviewQueue reviewQueue(int page) {
        var rows = visibility.pendingReviews(((long) page - 1) * REVIEW_PAGE_SIZE, REVIEW_PAGE_SIZE + 1);
        boolean hasNext = rows.size() > REVIEW_PAGE_SIZE;
        return new ReviewQueue(rows.subList(0, Math.min(rows.size(), REVIEW_PAGE_SIZE)), hasNext);
    }

    public String pendingOwner(long profileId) {
        return visibility.findPendingEmail(profileId).orElseThrow(this::missingProfile);
    }

    @Transactional
    public void review(String reviewerEmail, long profileId, ProfileReviewForm form) {
        long reviewerId = visibility.findActiveReviewer(reviewerEmail)
                .orElseThrow(() -> new AccessDeniedException("Cần quyền quản trị để duyệt hồ sơ."));
        if (form.decision() == null || form.missingReason() || form.reason().length() > 1000) {
            throw new BusinessRuleException("Quyết định hoặc lý do không hợp lệ.");
        }
        var current = visibility.lockForReview(profileId).orElseThrow(this::missingProfile);
        if (current != ProfileVisibility.PENDING || visibility.changePending(profileId, form.decision().visibility()) != 1) {
            throw new BusinessRuleException("Hồ sơ không còn chờ duyệt.");
        }
        if (visibility.recordReview(profileId, reviewerId, form.decision(), form.reason()) != 1) {
            throw new IllegalStateException("Không ghi được lịch sử duyệt hồ sơ.");
        }
        notifications.profileReviewed(profileId, form.decision());
    }

    public record ReviewQueue(List<PendingReview> rows, boolean hasNext) {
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
            List<String> missingRequirements, String rejectionReason) {
        public boolean canSubmit() {
            return showSubmit && missingRequirements.isEmpty();
        }
    }
}
