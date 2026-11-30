package com.example.talentlink.model;

public enum NotificationEvent {
    PROFILE_APPROVED("Hồ sơ đã được duyệt", "Hồ sơ của bạn đã chuyển sang công khai.", "/me/profile#publication"),
    PROFILE_REJECTED("Hồ sơ bị từ chối", "Mở hồ sơ để xem lý do.", "/me/profile#publication"),
    INTERVIEW_NEW("Yêu cầu phỏng vấn mới", "Có yêu cầu chờ quản trị xử lý.", "/admin/interviews"),
    INTERVIEW_FORWARDED("Lời mời phỏng vấn mới", "Mở yêu cầu để xem lịch đề xuất và phản hồi.", "/me/interviews"),
    INTERVIEW_ACCEPTED("Ứng viên đã chấp nhận", "Lịch phỏng vấn theo giờ đề xuất đã được chốt.", "/partner/interviews"),
    INTERVIEW_DECLINED("Ứng viên đã từ chối", "Mở yêu cầu để xem phản hồi của ứng viên.", "/partner/interviews");

    private final String title;
    private final String body;
    private final String destination;

    NotificationEvent(String title, String body, String destination) {
        this.title = title;
        this.body = body;
        this.destination = destination;
    }

    public String title() {
        return title;
    }

    public String body() {
        return body;
    }

    public String destination(long referenceId) {
        return destination.endsWith("/interviews") ? destination + "?requestId=" + referenceId : destination;
    }
}
