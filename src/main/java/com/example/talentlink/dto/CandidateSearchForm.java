package com.example.talentlink.dto;

import java.util.List;
import java.util.Objects;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CandidateSearchForm(
        @Size(max = 150) String keyword,
        @Size(max = 150) String location,
        @Size(max = 30) List<@Min(1) Long> skills,
        @Min(1) @Max(5) Integer minLevel,
        Sort sort,
        @Min(1) Integer page) {

    public CandidateSearchForm {
        keyword = keyword == null ? "" : keyword.strip();
        location = location == null ? "" : location.strip();
        skills = skills == null ? List.of() : skills.stream().filter(Objects::nonNull).distinct().toList();
        minLevel = minLevel == null ? 1 : minLevel;
        sort = sort == null ? Sort.RECENT : sort;
        page = page == null ? 1 : page;
    }

    public enum Sort {
        RECENT, COMPLETION
    }
}
