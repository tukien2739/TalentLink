package com.example.talentlink.dto;

import com.example.talentlink.model.ProfileVisibility;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProfileReviewForm(
        @NotNull(message = "Chọn quyết định duyệt.") Decision decision,
        @Size(max = 1000, message = "Lý do tối đa 1000 ký tự.") String reason) {

    public ProfileReviewForm {
        reason = reason == null ? "" : reason.strip();
    }

    public boolean missingReason() {
        return decision == Decision.REJECTED && reason.isBlank();
    }

    public enum Decision {
        APPROVED(ProfileVisibility.PUBLIC),
        REJECTED(ProfileVisibility.REJECTED);

        private final ProfileVisibility visibility;

        Decision(ProfileVisibility visibility) {
            this.visibility = visibility;
        }

        public ProfileVisibility visibility() {
            return visibility;
        }
    }
}
