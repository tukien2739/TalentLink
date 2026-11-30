package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.exception.BusinessRuleException;
import com.example.talentlink.repository.InterviewRequestRepository;
import com.example.talentlink.service.InterviewRequestService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class InterviewWorkflowController {

    private static final String ADMIN = "/admin/interviews";
    private static final String STUDENT = "/me/interviews";
    private static final int PAGE_SIZE = 10;

    private final InterviewRequestRepository requests;
    private final InterviewRequestService interviews;

    public InterviewWorkflowController(InterviewRequestRepository requests, InterviewRequestService interviews) {
        this.requests = requests;
        this.interviews = interviews;
    }

    @GetMapping(ADMIN)
    public String admin(@RequestParam(defaultValue = "1") int page, @RequestParam(required = false) Long requestId,
            Principal principal, Model model) {
        return list(page, requestId, principal, model, true);
    }

    @GetMapping(STUDENT)
    public String student(@RequestParam(defaultValue = "1") int page, @RequestParam(required = false) Long requestId,
            Principal principal, Model model) {
        return list(page, requestId, principal, model, false);
    }

    private String list(int page, Long requestId, Principal principal, Model model, boolean admin) {
        int current = requestId == null ? Math.max(page, 1) : 1;
        long offset = ((long) current - 1) * PAGE_SIZE;
        var rows = admin ? requests.listForAdmin(principal.getName(), requestId, offset, PAGE_SIZE + 1)
                : requests.listForStudent(principal.getName(), requestId, offset, PAGE_SIZE + 1);
        model.addAttribute("rows", rows.subList(0, Math.min(PAGE_SIZE, rows.size())));
        model.addAttribute("hasNext", rows.size() > PAGE_SIZE);
        model.addAttribute("page", current);
        model.addAttribute("requestId", requestId);
        model.addAttribute("admin", admin);
        model.addAttribute("listPath", admin ? ADMIN : STUDENT);
        model.addAttribute("title", admin ? "Xử lý yêu cầu phỏng vấn" : "Lời mời phỏng vấn");
        model.addAttribute("interviewTimes", interviews);
        return "interviews/interview-workflow";
    }

    @PostMapping(ADMIN + "/{id}/forward")
    public String forward(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        try {
            interviews.forward(principal.getName(), id);
            redirect.addFlashAttribute("successMessage", "Đã chuyển yêu cầu cho sinh viên.");
        } catch (BusinessRuleException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:" + ADMIN;
    }

    @PostMapping(ADMIN + "/{id}/cancel")
    public String cancel(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        try {
            interviews.cancel(principal.getName(), id);
            redirect.addFlashAttribute("successMessage", "Đã hủy yêu cầu phỏng vấn.");
        } catch (BusinessRuleException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:" + ADMIN;
    }

    @PostMapping(STUDENT + "/{id}/accept")
    public String accept(@PathVariable long id, Principal principal, RedirectAttributes redirect) {
        try {
            interviews.accept(principal.getName(), id);
            redirect.addFlashAttribute("successMessage", "Đã chốt lịch phỏng vấn.");
        } catch (BusinessRuleException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:" + STUDENT;
    }

    @PostMapping(STUDENT + "/{id}/decline")
    public String decline(@PathVariable long id, @RequestParam(required = false) String reason,
            Principal principal, RedirectAttributes redirect) {
        try {
            interviews.decline(principal.getName(), id, reason);
            redirect.addFlashAttribute("successMessage", "Đã từ chối yêu cầu phỏng vấn.");
        } catch (BusinessRuleException exception) {
            redirect.addFlashAttribute("declineErrorId", id);
            redirect.addFlashAttribute("declineError", exception.getMessage());
            if (reason != null) {
                redirect.addFlashAttribute("declineInput", reason.substring(0, Math.min(reason.length(), 1000)));
            }
        }
        return "redirect:" + STUDENT;
    }
}
