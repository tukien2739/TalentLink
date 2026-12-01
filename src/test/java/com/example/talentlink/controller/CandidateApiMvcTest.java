package com.example.talentlink.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

import com.example.talentlink.config.CandidateApiSecurityConfig;
import com.example.talentlink.config.SecurityConfig;
import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.service.CandidateSearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CandidateApiController.class)
@Import({SecurityConfig.class, CandidateApiSecurityConfig.class})
class CandidateApiMvcTest {

    private static final String OWNER = "partner@example.test";
    private static final String TEST_HEADER = "A".repeat(43);
    @Autowired MockMvc mvc;
    @MockitoBean UserDetailsService users;
    @MockitoBean JdbcClient jdbc;
    @MockitoBean CandidateSearchService candidates;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) throws NoSuchAlgorithmException {
        var hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(TEST_HEADER.getBytes(StandardCharsets.US_ASCII)));
        properties.add("TALENTLINK_CANDIDATE_API_KEYS", () -> OWNER + "=" + hash);
    }

    @Test
    void rejectsMissingKeyAndQueryStringKey() throws Exception {
        mvc.perform(get("/api/candidates").param("key", TEST_HEADER))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("MISSING_OR_INVALID_API_KEY"));
        verifyNoInteractions(candidates);
    }

    @Test
    void deniesValidKeyForLockedOrNonPartnerAccount() throws Exception {
        when(users.loadUserByUsername(OWNER)).thenReturn(User.withUsername(OWNER).password("unused")
                .roles("PARTNER").accountLocked(true).build(), User.withUsername(OWNER).password("unused")
                .roles("STUDENT").build());
        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/api/candidates").header("X-API-Key", TEST_HEADER)).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(candidates);
    }

    @Test
    void filtersWithSameFormAsWebAndKeepsPagination() throws Exception {
        partner();
        when(candidates.search(any())).thenReturn(new CandidateSearchService.Page(List.of(), true));
        mvc.perform(get("/api/candidates").header("X-API-Key", TEST_HEADER)
                        .param("keyword", "QA").param("skills", "1", "2").param("minLevel", "3").param("page", "2"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.page").value(2)).andExpect(jsonPath("$.hasNext").value(true));
        verify(candidates).search(new CandidateSearchForm("QA", "", List.of(1L, 2L), 3,
                CandidateSearchForm.Sort.RECENT, 2));
    }

    @Test
    void rejectsInvalidFiltersBeforeSearching() throws Exception {
        partner();
        mvc.perform(get("/api/candidates").header("X-API-Key", TEST_HEADER).param("minLevel", "6"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("INVALID_FILTER"));
        verifyNoInteractions(candidates);
    }

    private void partner() {
        when(users.loadUserByUsername(OWNER)).thenReturn(User.withUsername(OWNER).password("unused")
                .roles("PARTNER").build());
    }
}
