package com.example.talentlink.controller;

import java.security.Principal;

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

    public PartnerCandidateController(ProfilePreviewService previews, StudentAvatarService avatars) {
        this.previews = previews;
        this.avatars = avatars;
    }

    @GetMapping
    public String detail(@PathVariable long id, Principal principal, Model model) {
        model.addAttribute("preview", previews.viewPublic(id, principal.getName()));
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
