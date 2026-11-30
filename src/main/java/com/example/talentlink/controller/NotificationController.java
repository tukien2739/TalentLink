package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.repository.NotificationRepository;
import com.example.talentlink.service.NotificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private static final int PAGE_SIZE = 10;
    private final NotificationRepository notifications;
    private final NotificationService service;

    public NotificationController(NotificationRepository notifications, NotificationService service) {
        this.notifications = notifications;
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Principal principal, Model model) {
        int current = Math.max(page, 1);
        var rows = notifications.listOwn(principal.getName(), ((long) current - 1) * PAGE_SIZE, PAGE_SIZE + 1);
        model.addAttribute("page", current);
        model.addAttribute("rows", rows.subList(0, Math.min(PAGE_SIZE, rows.size())));
        model.addAttribute("hasNext", rows.size() > PAGE_SIZE);
        return "notifications/inbox";
    }

    @PostMapping("/{id}/open")
    public String open(@PathVariable long id, Principal principal) {
        return "redirect:" + service.openFor(principal.getName(), id);
    }

    @PostMapping("/read-all")
    public String markAllRead(Principal principal) {
        service.markAllRead(principal.getName());
        return "redirect:/notifications";
    }
}
