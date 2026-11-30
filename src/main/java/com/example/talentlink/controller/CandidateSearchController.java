package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.dto.CandidateSearchForm;
import com.example.talentlink.repository.ShortlistRepository;
import com.example.talentlink.service.CandidateSearchService.Candidate;
import com.example.talentlink.service.CandidateSearchService;
import com.example.talentlink.repository.SkillRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class CandidateSearchController {

    private static final String PATH = "/partner/candidates";

    private final CandidateSearchService candidates;
    private final SkillRepository skills;
    private final ShortlistRepository shortlists;

    public CandidateSearchController(CandidateSearchService candidates, SkillRepository skills,
            ShortlistRepository shortlists) {
        this.candidates = candidates;
        this.skills = skills;
        this.shortlists = shortlists;
    }

    @GetMapping(PATH)
    public String search(@Valid @ModelAttribute("filter") CandidateSearchForm filter, BindingResult errors,
            HttpServletRequest request, Principal principal, Model model) {
        model.addAttribute("catalog", skills.findVisible());
        if (!errors.hasErrors()) {
            var result = candidates.search(filter);
            model.addAttribute("result", result);
            model.addAttribute("savedIds", shortlists.savedIds(principal.getName(),
                    result.rows().stream().map(Candidate::id).toList()));
            model.addAttribute("shortlistReturn", pageUrl("", filter, filter.page()));
            if (filter.page() > 1) {
                model.addAttribute("previous", pageUrl(request.getContextPath(), filter, filter.page() - 1L));
            }
            if (result.hasNext()) {
                model.addAttribute("next", pageUrl(request.getContextPath(), filter, filter.page() + 1L));
            }
        }
        return "partner/candidates";
    }

    private static String pageUrl(String contextPath, CandidateSearchForm filter, long page) {
        var url = UriComponentsBuilder.fromPath(contextPath + PATH).queryParam("keyword", "{keyword}")
                .queryParam("location", "{location}").queryParam("minLevel", filter.minLevel())
                .queryParam("sort", filter.sort()).queryParam("page", page);
        filter.skills().forEach(skill -> url.queryParam("skills", skill));
        return url.encode().buildAndExpand(filter.keyword(), filter.location()).toUriString();
    }
}
