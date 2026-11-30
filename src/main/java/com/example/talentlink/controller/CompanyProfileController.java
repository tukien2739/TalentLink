package com.example.talentlink.controller;

import java.io.IOException;
import java.security.Principal;

import com.example.talentlink.dto.CompanyProfileForm;
import com.example.talentlink.dto.StudentProjectForm;
import com.example.talentlink.service.CompanyProfileService;
import com.example.talentlink.validation.CompanyLogoImage;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CompanyProfileController {

    private static final String ROUTE = "/partner/company";
    private static final String VIEW = "partner/company";
    private final CompanyProfileService companies;

    public CompanyProfileController(CompanyProfileService companies) {
        this.companies = companies;
    }

    @GetMapping(ROUTE)
    public String edit(Principal principal, Model model) {
        var company = companies.findOwn(principal.getName());
        model.addAttribute("companyForm", company.form());
        model.addAttribute("hasLogo", company.logoKey() != null);
        return VIEW;
    }

    @PostMapping(ROUTE)
    public String save(@Valid @ModelAttribute("companyForm") CompanyProfileForm form, BindingResult errors,
            @RequestParam(name = "logo", required = false) MultipartFile logo, Principal principal,
            Model model, RedirectAttributes redirect) {
        String email = principal.getName();
        if (form.websiteUrl() != null && !errors.hasFieldErrors("websiteUrl")
                && !StudentProjectForm.validUrl(form.websiteUrl(), false)) {
            errors.rejectValue("websiteUrl", "invalidUrl", "Nhập địa chỉ website hợp lệ bắt đầu bằng http:// hoặc https://.");
        }
        if (!errors.hasErrors()) {
            try {
                CompanyLogoImage image = logo == null || (logo.isEmpty() && "".equals(logo.getOriginalFilename()))
                        ? null : CompanyLogoImage.read(logo);
                companies.update(email, form, image);
                redirect.addFlashAttribute("successMessage", "Đã lưu thông tin công ty.");
                return "redirect:" + ROUTE;
            } catch (CompanyLogoImage.InvalidLogo error) {
                model.addAttribute("logoError", error.getMessage());
            } catch (IOException error) {
                model.addAttribute("logoError", "Không thể lưu logo. Vui lòng chọn lại ảnh và thử lại.");
            }
        }
        model.addAttribute("hasLogo", companies.findOwn(email).logoKey() != null);
        return VIEW;
    }

    @GetMapping(ROUTE + "/logo")
    public ResponseEntity<byte[]> logo(Principal principal) throws IOException {
        var logo = companies.readLogo(principal.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(logo.mediaType())
                .header("X-Content-Type-Options", "nosniff").body(logo.bytes());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String oversizedLogo(RedirectAttributes redirect) {
        redirect.addFlashAttribute("logoError", "Logo phải có dung lượng tối đa 2 MB.");
        return "redirect:" + ROUTE;
    }
}
