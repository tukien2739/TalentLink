package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.dto.ProfileReviewForm;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.service.ProfilePreviewService;
import com.example.talentlink.service.ProfileVisibilityService;
import com.example.talentlink.service.StudentAvatarService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
public class AdminProfileReviewController {

    private final ProfileVisibilityService visibility;
    private final ProfilePreviewService previews;
    private final StudentAvatarService avatars;

    public AdminProfileReviewController(ProfileVisibilityService visibility, ProfilePreviewService previews,
            StudentAvatarService avatars) {
        this.visibility = visibility;
        this.previews = previews;
        this.avatars = avatars;
    }

    @GetMapping
    public String queue(@RequestParam(defaultValue = "1") int page, Model model) {
        int currentPage = Math.max(1, page);
        model.addAttribute("page", currentPage);
        model.addAttribute("queue", visibility.reviewQueue(currentPage));
        return "admin/profile-reviews";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable long id, Model model) {
        model.addAttribute("reviewForm", new ProfileReviewForm(null, null));
        return showDetail(id, model);
    }

    @GetMapping("/{id}/avatar")
    public ResponseEntity<byte[]> avatar(@PathVariable long id) {
        return avatars.find(visibility.pendingOwner(id))
                .map(avatar -> ResponseEntity.ok().cacheControl(CacheControl.noStore())
                        .contentType(MediaType.parseMediaType(avatar.contentType())).body(avatar.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}")
    public String decide(@PathVariable long id, @Valid @ModelAttribute("reviewForm") ProfileReviewForm form,
            BindingResult errors, Principal principal, Model model, RedirectAttributes redirect) {
        if (form.missingReason()) {
            errors.rejectValue("reason", "required", "Nhập lý do khi từ chối hồ sơ.");
        }
        if (errors.hasErrors()) {
            return showDetail(id, model);
        }
        try {
            visibility.review(principal.getName(), id, form);
            redirect.addFlashAttribute("successMessage", "Đã lưu quyết định duyệt hồ sơ.");
        } catch (BusinessRuleException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/admin/reviews";
    }

    private String showDetail(long id, Model model) {
        model.addAttribute("profileId", id);
        model.addAttribute("preview", previews.findOwn(visibility.pendingOwner(id)));
        return "admin/profile-review";
    }
}
