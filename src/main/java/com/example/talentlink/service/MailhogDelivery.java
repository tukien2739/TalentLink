package com.example.talentlink.service;

import java.util.Locale;

import com.example.talentlink.config.MailhogConfig;
import com.example.talentlink.repository.NotificationRepository;
import com.example.talentlink.service.NotificationService.InterviewNotice;
import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@Profile(MailhogConfig.LOCAL_PROFILE)
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
public class MailhogDelivery {

    private static final Logger LOGGER = LoggerFactory.getLogger(MailhogDelivery.class);
    private static final String FROM = "talentlink@example.test";

    private final JavaMailSender sender;
    private final TemplateEngine templates;
    private final NotificationRepository notifications;

    public MailhogDelivery(JavaMailSender sender, TemplateEngine templates, NotificationRepository notifications) {
        this.sender = sender;
        this.templates = templates;
        this.notifications = notifications;
    }

    @Async
    public void resetCode(String recipient, String code) {
        Context context = new Context(Locale.forLanguageTag("vi"));
        context.setVariable("code", code);
        send(recipient, "Mã đặt lại mật khẩu TalentLink", "mail/reset-code", context);
    }

    @Async
    @TransactionalEventListener
    public void interview(InterviewNotice notice) {
        try {
            var event = notice.event();
            Context context = new Context(Locale.forLanguageTag("vi"));
            context.setVariable("title", event.title());
            context.setVariable("body", event.body());
            for (String address : notifications.interviewRecipients(notice.requestId(), event)) {
                send(address, event.title(), "mail/interview", context);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Không thể chuẩn bị mail phỏng vấn cục bộ.");
        }
    }

    private void send(String recipient, String subject, String template, Context context) {
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(FROM);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(templates.process(template, context), true);
            sender.send(message);
        } catch (MessagingException | RuntimeException exception) {
            LOGGER.warn("Không thể gửi mail cục bộ.");
        }
    }
}
