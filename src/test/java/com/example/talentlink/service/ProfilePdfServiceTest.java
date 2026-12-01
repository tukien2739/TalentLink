package com.example.talentlink.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.example.talentlink.dto.EducationForm;
import com.example.talentlink.dto.SkillForm.Category;
import com.example.talentlink.dto.StudentProfileForm;
import com.example.talentlink.repository.ProfilePreviewRepository.Candidate;
import com.example.talentlink.repository.ProfilePreviewRepository.CertificateSummary;
import com.example.talentlink.repository.StudentProjectRepository.Project;
import com.example.talentlink.repository.StudentSkillRepository.RatedSkill;
import com.example.talentlink.service.ProfilePreviewService.Preview;
import com.example.talentlink.service.StudentEducationService.Education;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProfilePdfServiceTest {

    private static final String EMAIL = "fixture@example.test";
    private static final String PHONE = "0912345678";

    private final ProfilePreviewService previews = mock(ProfilePreviewService.class);
    private final StudentProfileService profiles = mock(StudentProfileService.class);
    private ProfilePdfService pdfs;

    @BeforeEach
    void setUp() {
        var templates = new SpringTemplateEngine();
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        templates.setTemplateResolver(resolver);
        pdfs = new ProfilePdfService(previews, profiles, templates);
        Category category = Category.values()[0];
        Preview preview = new Preview(
                new Candidate(7, "Nguyễn Thị Ánh", "Kỹ sư phần mềm", "Từng làm tại Đà Nẵng. "
                        + EMAIL + " 0912 345 678", LocalDate.of(2000, 1, 1), "Kỹ sư", "Hà Nội", false),
                List.of(new Education(1, new EducationForm("Đại học Mẫu", "Công nghệ thông tin",
                        "2021-09-01", null, "3.6"))),
                Map.of(category, List.of(new RatedSkill(1, "Java", category, 4))),
                List.of(new Project(1, "Ứng dụng học tập", "Lập trình", "Java", null, null, "Phần mềm quản lý")),
                List.of(new CertificateSummary("Ngoại ngữ", "Trường Mẫu", LocalDate.of(2024, 1, 1), null)));
        when(previews.findOwn(EMAIL)).thenReturn(preview);
        when(previews.findPublic(7)).thenReturn(preview);
        when(profiles.findOwnProfile(EMAIL)).thenReturn(new StudentProfileForm("Nguyễn Thị Ánh", null, PHONE,
                null, null, null));
    }

    @Test
    void ownerCopyUsesVietnameseFontAndFitsTypicalProfile() throws Exception {
        try (var document = Loader.loadPDF(pdfs.own(EMAIL))) {
            assertThat(document.getNumberOfPages()).isBetween(1, 2);
            assertThat(new PDFTextStripper().getText(document)).contains("Nguyễn Thị Ánh", "Đà Nẵng", "Học vấn",
                    "Công nghệ thông tin", "Kỹ năng", "Java", "Ứng dụng học tập", "Ngoại ngữ", EMAIL, PHONE);
        }
    }

    @Test
    void publicCopyExcludesStructuredAndRecognizableInlineContact() throws Exception {
        try (var document = Loader.loadPDF(pdfs.publicProfile(7))) {
            assertThat(new PDFTextStripper().getText(document)).contains("Nguyễn Thị Ánh", "[ẩn liên hệ]")
                    .doesNotContain(EMAIL, PHONE, "0912 345 678", "Email:", "Điện thoại:");
        }
    }
}
