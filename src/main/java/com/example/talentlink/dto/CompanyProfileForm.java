package com.example.talentlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyProfileForm(
        @NotBlank(message = "Nhập tên công ty.")
        @Size(max = 200, message = "Tên công ty tối đa 200 ký tự.") String name,
        @Size(max = 200, message = "Lĩnh vực tối đa 200 ký tự.") String industry,
        @Size(max = 100, message = "Quy mô tối đa 100 ký tự.") String companySize,
        @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự.") String address,
        @Size(max = 2048, message = "Website tối đa 2048 ký tự.") String websiteUrl,
        @Size(max = 16000, message = "Giới thiệu tối đa 16.000 ký tự.") String description) {

    public CompanyProfileForm {
        name = normalize(name);
        industry = normalize(industry);
        companySize = normalize(companySize);
        address = normalize(address);
        websiteUrl = normalize(websiteUrl);
        description = normalize(description);
    }

    private static String normalize(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
