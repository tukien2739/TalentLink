package com.example.talentlink.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.OptionalLong;

import com.example.talentlink.dto.InterviewRequestForm;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.repository.InterviewRequestRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterviewRequestService {

    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String DUPLICATE = "Ứng viên đã có yêu cầu phỏng vấn đang xử lý.";

    private final InterviewRequestRepository requests;
    private final NotificationService notifications;

    public InterviewRequestService(InterviewRequestRepository requests, NotificationService notifications) {
        this.requests = requests;
        this.notifications = notifications;
    }

    public String publicCandidateName(long id) {
        return requests.publicCandidateName(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ công khai."));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void request(String owner, long profileId, InterviewRequestForm form) {
        if (!isFuture(form.proposedAt())) {
            throw new BusinessRuleException("Thời gian đề xuất phải sau hiện tại.");
        }
        if (!requests.lockActivePartner(owner)) {
            throw new AccessDeniedException("Cần quyền đối tác để gửi yêu cầu.");
        }
        requests.lockPublicCandidateName(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ công khai."));
        OptionalLong created;
        try {
            created = requests.add(owner, profileId, form, toUtc(form.proposedAt()));
        } catch (DuplicateKeyException exception) {
            throw new BusinessRuleException(DUPLICATE);
        }
        if (created.isEmpty()) {
            throw new BusinessRuleException(DUPLICATE);
        }
        notifications.interviewCreated(created.getAsLong());
    }

    public boolean isFuture(LocalDateTime proposedAt) {
        return toUtc(proposedAt).toInstant(ZoneOffset.UTC).isAfter(Instant.now());
    }

    static LocalDateTime toUtc(LocalDateTime proposedAt) {
        return proposedAt.atZone(LOCAL_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    @Transactional
    public void forward(String admin, long id) {
        if (!requests.forward(admin, id)) {
            throw new BusinessRuleException("Yêu cầu không còn chờ xử lý hoặc thời gian đề xuất đã qua.");
        }
        notifications.interviewForwarded(id);
    }

    public void cancel(String admin, long id) {
        if (!requests.cancel(admin, id)) {
            throw new BusinessRuleException("Yêu cầu không còn ở trạng thái có thể hủy.");
        }
    }

    @Transactional
    public void accept(String student, long id) {
        respond(student, id, true, "");
    }

    @Transactional
    public void decline(String student, long id, String reason) {
        String text = reason == null ? "" : reason.strip();
        if (text.isBlank() || text.length() > 1000) {
            throw new BusinessRuleException("Nhập lý do từ chối từ 1 đến 1000 ký tự.");
        }
        respond(student, id, false, text);
    }

    private void respond(String student, long id, boolean accepted, String reason) {
        if (!requests.respond(student, id, accepted, reason)) {
            throw new BusinessRuleException("Yêu cầu không còn có thể phản hồi.");
        }
        notifications.interviewResponded(id, accepted);
    }

    public boolean isFutureUtc(LocalDateTime utc) {
        return utc != null && utc.toInstant(ZoneOffset.UTC).isAfter(Instant.now());
    }

    public String displayTime(LocalDateTime utc) {
        if (utc == null) {
            return "Chưa có thời gian";
        }
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(LOCAL_ZONE).format(DISPLAY_FORMAT);
    }
}
