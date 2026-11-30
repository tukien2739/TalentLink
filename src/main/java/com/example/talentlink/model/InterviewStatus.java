package com.example.talentlink.model;

public enum InterviewStatus {
    PENDING("Chờ xử lý"), FORWARDED("Đã chuyển cho sinh viên"), ACCEPTED("Đã chấp nhận"),
    DECLINED("Đã từ chối"), CANCELLED("Đã hủy");

    private final String label;

    InterviewStatus(String label) {
        this.label = label;
    }

    public boolean canCancel() {
        return this == PENDING || this == FORWARDED || this == ACCEPTED;
    }

    public String label() {
        return label;
    }
}
