package com.example.talentlink.controller;

import java.util.Map;

import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.service.CandidateSearchService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CandidateApiController {

    private final CandidateSearchService candidates;

    public CandidateApiController(CandidateSearchService candidates) {
        this.candidates = candidates;
    }

    @GetMapping(value = "/api/candidates", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> search(@Valid @ModelAttribute CandidateSearchForm filter, BindingResult errors) {
        if (errors.hasErrors()) {
            var fields = errors.getFieldErrors().stream().map(error -> error.getField()).distinct().toList();
            return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                    .body(Map.of("error", "INVALID_FILTER", "fields", fields));
        }
        var page = candidates.search(filter);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("page", filter.page(), "hasNext", page.hasNext(), "rows", page.rows()));
    }
}
