package com.example.talentlink.controller;

import java.security.Principal;

import com.example.talentlink.service.ProfilePdfService;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ProfilePdfController {

    private final ProfilePdfService pdfs;

    public ProfilePdfController(ProfilePdfService pdfs) {
        this.pdfs = pdfs;
    }

    @GetMapping("/me/profile/export.pdf")
    public ResponseEntity<byte[]> own(Principal principal) {
        return attachment(pdfs.own(principal.getName()));
    }

    @GetMapping("/partner/candidates/{id}/export.pdf")
    public ResponseEntity<byte[]> publicProfile(@PathVariable long id) {
        return attachment(pdfs.publicProfile(id));
    }

    private ResponseEntity<byte[]> attachment(byte[] pdf) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("ho-so.pdf").build().toString())
                .body(pdf);
    }
}
