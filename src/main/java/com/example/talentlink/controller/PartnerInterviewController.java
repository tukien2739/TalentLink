package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.dto.InterviewRequestForm;
import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.repository.InterviewRequestRepository;
import com.example.talentlink.service.InterviewRequestService;
import jakarta.validation.Valid;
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
@RequestMapping("/partner/interviews")
public class PartnerInterviewController {

    private static final int PAGE_SIZE = 10;
    private final InterviewRequestRepository requests;
    private final InterviewRequestService interviews;

    public PartnerInterviewController(InterviewRequestRepository requests, InterviewRequestService interviews) {
        this.requests = requests;
        this.interviews = interviews;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, @RequestParam(required = false) Long requestId,
            Principal principal, Model model) {
        int current = Math.max(page, 1);
        var rows = requests.listOwn(principal.getName(), requestId, requestId == null ? ((long) current - 1) * PAGE_SIZE : 0,
                PAGE_SIZE + 1);
        model.addAttribute("page", requestId == null ? current : 1);
        model.addAttribute("requestId", requestId);
        model.addAttribute("rows", rows.subList(0, Math.min(PAGE_SIZE, rows.size())));
        model.addAttribute("hasNext", rows.size() > PAGE_SIZE);
        model.addAttribute("interviewTimes", interviews);
        return "partner/interviews";
    }

    @GetMapping("/new/{profileId}")
    public String form(@PathVariable long profileId, Model model) {
        model.addAttribute("form", new InterviewRequestForm(null, null, null, null));
        return showForm(profileId, model);
    }

    @PostMapping("/new/{profileId}")
    public String send(@PathVariable long profileId, @Valid @ModelAttribute("form") InterviewRequestForm form,
            BindingResult errors, Principal principal, Model model, RedirectAttributes redirect) {
        if (!errors.hasFieldErrors("proposedAt") && !interviews.isFuture(form.proposedAt())) {
            errors.rejectValue("proposedAt", "future", "Thời gian đề xuất phải sau hiện tại.");
        }
        if (errors.hasErrors()) {
            return showForm(profileId, model);
        }
        try {
            interviews.request(principal.getName(), profileId, form);
        } catch (BusinessRuleException exception) {
            errors.reject("interview", exception.getMessage());
            return showForm(profileId, model);
        }
        redirect.addFlashAttribute("successMessage", "Đã gửi yêu cầu phỏng vấn.");
        return "redirect:/partner/interviews";
    }

    private String showForm(long profileId, Model model) {
        model.addAttribute("candidateName", interviews.publicCandidateName(profileId));
        model.addAttribute("profileId", profileId);
        model.addAttribute("modes", InterviewRequestForm.MeetingMode.values());
        return "partner/interview-form";
    }
}
