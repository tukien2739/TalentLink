package com.example.talentlink.controller;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartnerShortlistControllerTest {

    @ParameterizedTest
    @ValueSource(strings = {"/partner/candidates?page=2&skills=1", "/partner/candidates/7", "/partner/shortlist?page=2"})
    void acceptsOnlyKnownApplicationPaths(String path) {
        assertEquals(path, PartnerShortlistController.safeReturn(path, 7));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://example.test/partner/candidates", "//example.test/partner/candidates",
            "/partner/candidates/8", "/partner/candidates%2f..", "/partner/candidates#anything"})
    void rejectsOtherPathsAndExternalDestinations(String path) {
        assertEquals("/partner/shortlist", PartnerShortlistController.safeReturn(path, 7));
    }
}
