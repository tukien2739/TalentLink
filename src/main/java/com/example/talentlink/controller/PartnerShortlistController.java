package com.example.talentlink.controller;

import java.net.URI;
import java.security.Principal;

import com.example.talentlink.dto.ShortlistForm;
import com.example.talentlink.repository.ShortlistRepository;
import jakarta.validation.Valid;
import org.springframework.dao.DuplicateKeyException;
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
@RequestMapping("/partner/shortlist")
public class PartnerShortlistController {

    private static final int PAGE_SIZE = 10;
    private static final String SEARCH = "/partner/candidates";
    private static final String SHORTLIST = "/partner/shortlist";

    private final ShortlistRepository shortlists;

    public PartnerShortlistController(ShortlistRepository shortlists) {
        this.shortlists = shortlists;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Principal principal, Model model) {
        int current = Math.max(1, page);
        var entries = shortlists.listOwn(principal.getName(), ((long) current - 1) * PAGE_SIZE, PAGE_SIZE + 1);
        model.addAttribute("page", current);
        model.addAttribute("rows", entries.subList(0, Math.min(PAGE_SIZE, entries.size())));
        model.addAttribute("hasNext", entries.size() > PAGE_SIZE);
        return "partner/shortlist";
    }

    @PostMapping("/{profileId}/add")
    public String add(@PathVariable long profileId, @Valid @ModelAttribute ShortlistForm form, BindingResult errors,
            Principal principal, RedirectAttributes redirect) {
        if (errors.hasFieldErrors("note")) {
            redirect.addFlashAttribute("shortlistNoteProfile", profileId);
            redirect.addFlashAttribute("shortlistNoteError", errors.getFieldError("note").getDefaultMessage());
            redirect.addFlashAttribute("shortlistNoteInput", form.note().substring(0, 1000));
        } else {
            try {
                if (shortlists.add(principal.getName(), profileId, form.note())) {
                    redirect.addFlashAttribute("successMessage", "Đã lưu ứng viên.");
                } else {
                    redirect.addFlashAttribute("errorMessage", "Hồ sơ không còn công khai.");
                    return "redirect:" + SEARCH;
                }
            } catch (DuplicateKeyException exception) {
                redirect.addFlashAttribute("infoMessage", "Ứng viên đã có trong shortlist.");
            }
        }
        return "redirect:" + safeReturn(form.returnTo(), profileId);
    }

    @PostMapping("/{profileId}/remove")
    public String remove(@PathVariable long profileId, @RequestParam(required = false) String returnTo,
            Principal principal, RedirectAttributes redirect) {
        if (shortlists.remove(principal.getName(), profileId)) {
            redirect.addFlashAttribute("successMessage", "Đã bỏ ứng viên khỏi shortlist.");
        }
        return "redirect:" + safeReturn(returnTo, profileId);
    }

    static String safeReturn(String target, long id) {
        if (target != null && target.length() <= 4096) {
            try {
                URI uri = URI.create(target);
                String path = uri.getRawPath();
                if (uri.getScheme() == null && uri.getRawAuthority() == null && uri.getRawFragment() == null
                        && (SEARCH.equals(path) || (SEARCH + "/" + id).equals(path) || SHORTLIST.equals(path))) {
                    return uri.toASCIIString();
                }
            } catch (IllegalArgumentException exception) {
                return SHORTLIST;
            }
        }
        return SHORTLIST;
    }
}
