package com.example.talentlink.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.example.talentlink.config.SecurityConfig;
import com.example.talentlink.repository.CertificateRepository;
import com.example.talentlink.repository.ProfilePreviewRepository.Candidate;
import com.example.talentlink.repository.ShortlistRepository;
import com.example.talentlink.service.CertificateService;
import com.example.talentlink.service.NotificationService;
import com.example.talentlink.service.ProfilePreviewService;
import com.example.talentlink.service.ProfilePreviewService.Preview;
import com.example.talentlink.service.StudentAvatarService;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CertificateController.class, PartnerCandidateController.class})
@Import({SecurityConfig.class, CertificateService.class})
class Sprint2SecurityMvcTest {

    private static final String STUDENT = "student-security@example.test";
    private static final String PARTNER = "partner-security@example.test";
    private static final String CERTIFICATES = "/me/profile/certificates";

    @Autowired MockMvc mvc;
    @MockitoBean UserDetailsService users;
    @MockitoBean(answers = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbc;
    @MockitoBean(name = "notificationService") NotificationService notifications;
    @MockitoBean CertificateRepository certificates;
    @MockitoBean ProfilePreviewService previews;
    @MockitoBean StudentAvatarService avatars;
    @MockitoBean ShortlistRepository shortlists;

    @Test
    void evidenceOfAnotherStudentIsNotReturned() throws Exception {
        when(certificates.findOwn(STUDENT, 72, false)).thenReturn(Optional.empty());
        mvc.perform(get(CERTIFICATES + "/72/evidence").session(session(STUDENT, "STUDENT"))
                        .param("email", "another-student@example.test"))
                .andExpect(status().isNotFound());
        verify(certificates).findOwn(STUDENT, 72, false);
    }

    @Test
    void missingCsrfCannotRemoveCertificate() throws Exception {
        mvc.perform(post(CERTIFICATES + "/72/remove").session(session(STUDENT, "STUDENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(certificates);
    }

    @Test
    void bytesThatAreNotPngAreRejectedBeforeStorage() throws Exception {
        var file = new MockMultipartFile("evidence", "fixture.png", "image/png",
                "Tệp văn bản giả cho kiểm thử".getBytes(StandardCharsets.UTF_8));
        when(certificates.listOwn(STUDENT)).thenReturn(List.of());
        var session = session(STUDENT, "STUDENT");
        var page = mvc.perform(get(CERTIFICATES).session(session)).andExpect(status().isOk()).andReturn();
        var csrf = (CsrfToken) page.getRequest().getAttribute(CsrfToken.class.getName());
        org.mockito.Mockito.clearInvocations(certificates);
        mvc.perform(multipart(CERTIFICATES).file(file).session(session)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("name", "Chứng chỉ mẫu").param("issuer", "Trường Mẫu")
                        .param("issuedOn", "2025-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("certificateForm", "evidence", "invalidEvidence"));
        verify(certificates).listOwn(STUDENT);
        org.mockito.Mockito.verifyNoMoreInteractions(certificates);
    }

    @Test
    void publicCandidatePageDoesNotRenderStructuredContactFields() throws Exception {
        stubCandidate("Giới thiệu học tập");
        mvc.perform(get("/partner/candidates/7").session(session(PARTNER, "PARTNER"))
                        .param("email", STUDENT).param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ứng viên mẫu")))
                .andExpect(content().string(not(containsString(STUDENT))))
                .andExpect(content().string(not(containsString("0912345678"))))
                .andExpect(content().string(not(containsString("Điện thoại"))));
    }

    @Test
    void candidateDescriptionRendersMarkupAsText() throws Exception {
        stubCandidate("<em>Dữ liệu nhập</em>");
        mvc.perform(get("/partner/candidates/7").session(session(PARTNER, "PARTNER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;em&gt;Dữ liệu nhập&lt;/em&gt;")))
                .andExpect(content().string(not(containsString("<em>Dữ liệu nhập</em>"))));
    }

    private void stubCandidate(String description) {
        when(previews.viewPublic(7, PARTNER)).thenReturn(new Preview(new Candidate(7, "Ứng viên mẫu", null,
                description, LocalDate.of(2000, 1, 1), null, null, false), List.of(), Map.of(), List.of(), List.of()));
        when(shortlists.savedIds(PARTNER, List.of(7L))).thenReturn(java.util.Set.of());
    }

    private MockHttpSession session(String email, String role) {
        when(jdbc.sql("SELECT NOT is_locked FROM users WHERE email = :email")
                .param("email", email).query(Boolean.class).optional()).thenReturn(Optional.of(true));
        var account = User.withUsername(email).password("unused").roles(role).build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(account, null, account.getAuthorities()));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
