package com.example.talentlink.controller;

import java.util.Optional;

import com.example.talentlink.config.SecurityConfig;
import com.example.talentlink.repository.InterviewRequestRepository;
import com.example.talentlink.repository.NotificationRepository;
import com.example.talentlink.repository.ShortlistRepository;
import com.example.talentlink.repository.SkillRepository;
import com.example.talentlink.service.CandidateSearchService;
import com.example.talentlink.service.InterviewRequestService;
import com.example.talentlink.service.NotificationService;
import com.example.talentlink.service.ProfilePreviewService;
import com.example.talentlink.service.ProfileVisibilityService;
import com.example.talentlink.service.StudentAvatarService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AdminProfileReviewController.class, CandidateSearchController.class, PartnerShortlistController.class,
        PartnerInterviewController.class, InterviewWorkflowController.class, NotificationController.class})
@Import(SecurityConfig.class)
class Sprint2AuthorizationMvcTest {

    private static final String OWNER = "fixture@example.test";
    @Autowired MockMvc mvc;
    @MockitoBean UserDetailsService users;
    @MockitoBean(answers = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbc;
    @MockitoBean ProfileVisibilityService profiles;
    @MockitoBean ProfilePreviewService previews;
    @MockitoBean StudentAvatarService avatars;
    @MockitoBean CandidateSearchService candidates;
    @MockitoBean ShortlistRepository shortlists;
    @MockitoBean SkillRepository skills;
    @MockitoBean InterviewRequestRepository requests;
    @MockitoBean InterviewRequestService interviews;
    @MockitoBean NotificationRepository notificationRows;
    @MockitoBean(name = "notificationService") NotificationService notifications;

    @ParameterizedTest
    @CsvSource({
        "/admin/reviews, STUDENT",
        "/admin/reviews/7, PARTNER",
        "/partner/candidates, STUDENT",
        "/partner/candidates, ADMIN",
        "/partner/shortlist, STUDENT",
        "/partner/shortlist, ADMIN",
        "/partner/interviews/new/7, STUDENT",
        "/partner/interviews, ADMIN",
        "/me/interviews, PARTNER",
        "/admin/interviews, STUDENT"
    })
    void wrongRoleCannotReachController(String path, String role) throws Exception {
        mvc.perform(get(path).session(session(role))).andExpect(status().isForbidden());
        verifyNoInteractions(profiles, previews, candidates, shortlists, interviews, requests, notificationRows, notifications);
    }

    @ParameterizedTest
    @CsvSource({
        "/admin/reviews/7, ADMIN",
        "/partner/shortlist/7/add, PARTNER",
        "/partner/shortlist/7/remove, PARTNER",
        "/partner/interviews/new/7, PARTNER",
        "/admin/interviews/7/forward, ADMIN",
        "/admin/interviews/7/cancel, ADMIN",
        "/me/interviews/7/accept, STUDENT",
        "/me/interviews/7/decline, STUDENT",
        "/notifications/7/open, STUDENT",
        "/notifications/read-all, PARTNER"
    })
    void missingCsrfCannotReachMutatingHandler(String path, String role) throws Exception {
        mvc.perform(post(path).session(session(role))).andExpect(status().isForbidden());
        verifyNoInteractions(profiles, previews, candidates, shortlists, interviews, requests, notificationRows, notifications);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/notifications", "/partner/candidates"})
    void anonymousBrowserMustSignIn(String path) throws Exception {
        mvc.perform(get(path).accept(MediaType.TEXT_HTML))
                .andExpect(status().isFound()).andExpect(redirectedUrl("http://localhost/login"));
        verifyNoInteractions(notificationRows, notifications, candidates, skills);
    }

    private MockHttpSession session(String role) {
        when(jdbc.sql("SELECT NOT is_locked FROM users WHERE email = :email")
                .param("email", OWNER).query(Boolean.class).optional()).thenReturn(Optional.of(true));
        var principal = User.withUsername(OWNER).password("unused").roles(role).build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
