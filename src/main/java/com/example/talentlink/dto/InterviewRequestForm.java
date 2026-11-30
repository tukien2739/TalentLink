package com.example.talentlink.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

public record InterviewRequestForm(
        @NotBlank(message = "Nhập vị trí phỏng vấn.")
        @Size(max = 150, message = "Vị trí tối đa 150 ký tự.") String jobTitle,
        @NotNull(message = "Chọn hình thức phỏng vấn.") MeetingMode meetingMode,
        @NotNull(message = "Nhập thời gian đề xuất.")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime proposedAt,
        @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự.") String message) {

    public InterviewRequestForm {
        jobTitle = jobTitle == null ? "" : jobTitle.strip();
        message = message == null ? "" : message.strip();
    }

    public enum MeetingMode {
        ONLINE("Trực tuyến"), OFFLINE("Trực tiếp");
        private final String label;

        MeetingMode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }
}
