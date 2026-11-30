package com.example.talentlink.controller;

import java.security.Principal;
import java.util.List;

import com.example.talentlink.repository.ShortlistRepository;
import com.example.talentlink.service.ProfilePreviewService;
import com.example.talentlink.service.StudentAvatarService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/partner/candidates/{id}")
public class PartnerCandidateController {

    private final ProfilePreviewService previews;
    private final StudentAvatarService avatars;
    private final ShortlistRepository shortlists;

    public PartnerCandidateController(ProfilePreviewService previews, StudentAvatarService avatars, ShortlistRepository shortlists) {
        this.previews = previews;
        this.avatars = avatars;
        this.shortlists = shortlists;
    }

    @GetMapping
    public String detail(@PathVariable long id, Principal principal, Model model) {
        model.addAttribute("preview", previews.viewPublic(id, principal.getName()));
        model.addAttribute("savedIds", shortlists.savedIds(principal.getName(), List.of(id)));
        model.addAttribute("shortlistReturn", "/partner/candidates/" + id);
        return "partner/candidate-detail";
    }

    @GetMapping("/avatar")
    public ResponseEntity<byte[]> avatar(@PathVariable long id) {
        return avatars.findPublic(id)
                .map(avatar -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                        .contentType(MediaType.parseMediaType(avatar.contentType())).body(avatar.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
