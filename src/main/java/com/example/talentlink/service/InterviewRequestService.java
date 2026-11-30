package com.example.talentlink.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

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

    public InterviewRequestService(InterviewRequestRepository requests) {
        this.requests = requests;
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
        try {
            if (requests.add(owner, profileId, form, toUtc(form.proposedAt()))) {
                return;
            }
        } catch (DuplicateKeyException exception) {
            throw new BusinessRuleException(DUPLICATE);
        }
        throw new BusinessRuleException(DUPLICATE);
    }

    public boolean isFuture(LocalDateTime proposedAt) {
        return toUtc(proposedAt).toInstant(ZoneOffset.UTC).isAfter(Instant.now());
    }

    static LocalDateTime toUtc(LocalDateTime proposedAt) {
        return proposedAt.atZone(LOCAL_ZONE).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    public String displayTime(LocalDateTime utc) {
        if (utc == null) {
            return "Chưa có thời gian";
        }
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(LOCAL_ZONE).format(DISPLAY_FORMAT);
    }
}
