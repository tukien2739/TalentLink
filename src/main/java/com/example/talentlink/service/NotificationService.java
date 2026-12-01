package com.example.talentlink.service;

import com.example.talentlink.dto.ProfileReviewForm.Decision;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.model.NotificationEvent;
import com.example.talentlink.repository.NotificationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    static final String LIST_PATH = "/notifications";
    private final NotificationRepository notifications;

    private final ApplicationEventPublisher events;

    public NotificationService(NotificationRepository notifications, ApplicationEventPublisher events) {
        this.notifications = notifications;
        this.events = events;
    }

    public long countUnread(String owner) {
        return notifications.countUnread(owner);
    }

    @Transactional
    public String openFor(String owner, long id) {
        var notice = notifications.findOwn(owner, id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo."));
        notifications.markRead(owner, id);
        if (notice.referenceId() == null || notice.referenceId() <= 0) {
            return LIST_PATH;
        }
        try {
            return NotificationEvent.valueOf(notice.type()).destination(notice.referenceId());
        } catch (IllegalArgumentException exception) {
            return LIST_PATH;
        }
    }

    public void markAllRead(String owner) {
        notifications.markAllRead(owner);
    }

    public void profileReviewed(long profileId, Decision decision) {
        notifications.forCandidate(profileId, decision == Decision.APPROVED
                ? NotificationEvent.PROFILE_APPROVED : NotificationEvent.PROFILE_REJECTED);
    }

    public void interviewCreated(long id) {
        notifications.forAdmins(id, NotificationEvent.INTERVIEW_NEW);
        events.publishEvent(new InterviewNotice(id, NotificationEvent.INTERVIEW_NEW));
    }

    public void interviewForwarded(long id) {
        notifications.forInterviewStudent(id, NotificationEvent.INTERVIEW_FORWARDED);
        events.publishEvent(new InterviewNotice(id, NotificationEvent.INTERVIEW_FORWARDED));
    }

    public void interviewResponded(long id, boolean accepted) {
        var event = accepted ? NotificationEvent.INTERVIEW_ACCEPTED : NotificationEvent.INTERVIEW_DECLINED;
        notifications.forInterviewPartner(id, event);
        events.publishEvent(new InterviewNotice(id, event));
    }

    public record InterviewNotice(long requestId, NotificationEvent event) {}
}
