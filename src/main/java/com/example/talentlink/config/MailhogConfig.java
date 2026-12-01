package com.example.talentlink.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration(proxyBeanMethods = false)
@Profile(MailhogConfig.LOCAL_PROFILE)
@ConditionalOnProperty(name = "server.address", havingValue = "127.0.0.1")
@EnableAsync
public class MailhogConfig {

    public static final String LOCAL_PROFILE = "dev & mailhog & !prod & !production & !staging & !shared";

    @Bean
    JavaMailSender mailhogSender() {
        var sender = new JavaMailSenderImpl();
        sender.setHost("127.0.0.1");
        sender.setPort(1025);
        sender.setDefaultEncoding("UTF-8");
        var properties = sender.getJavaMailProperties();
        properties.setProperty("mail.smtp.connectiontimeout", "3000");
        properties.setProperty("mail.smtp.timeout", "3000");
        properties.setProperty("mail.smtp.writetimeout", "3000");
        return sender;
    }
}
