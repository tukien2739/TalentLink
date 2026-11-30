package com.example.talentlink.controller;

import java.util.Base64;

import com.example.talentlink.config.SecurityConfig;
import com.example.talentlink.service.CompanyProfileService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompanyProfileController.class)
@Import(SecurityConfig.class)
class CompanyProfileMvcTest {

    @Autowired MockMvc mvc;
    @MockitoBean CompanyProfileService companies;
    @MockitoBean UserDetailsService users;
    @MockitoBean(answers = Answers.RETURNS_DEEP_STUBS) JdbcClient jdbc;

    @Test
    void rejectsPartnerMultipartWithoutCsrfBeforeUpdatingCompanyOrLogo() throws Exception {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAACklEQVR4nGNgAAIAAAUAAYoz4wAAAAAASUVORK5CYII=");
        var logo = new MockMultipartFile("logo", "logo.png", "image/png", png);
        var principal = User.withUsername("partner@example.test").password("unused").roles("PARTNER").build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        mvc.perform(multipart("/partner/company").file(logo).param("name", "Company update")
                        .session(session))
                .andExpect(status().isForbidden());

        verifyNoInteractions(companies);
    }
}
