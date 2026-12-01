package com.example.talentlink.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import com.example.talentlink.service.ProfilePreviewService.Preview;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class ProfilePdfService {

    private static final String FONT = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final Pattern EMAIL = Pattern.compile("[\\p{L}\\p{N}._%+-]+@[\\p{L}\\p{N}.-]+\\.[\\p{L}]{2,}");
    private static final Pattern PHONE = Pattern.compile("(?<![\\p{L}\\d])\\+?\\d(?:[ .()\\u00a0-]*\\d){7,14}(?!\\d)");

    private final ProfilePreviewService previews;
    private final StudentProfileService profiles;
    private final TemplateEngine templates;

    public ProfilePdfService(ProfilePreviewService previews, StudentProfileService profiles, TemplateEngine templates) {
        this.previews = previews;
        this.profiles = profiles;
        this.templates = templates;
    }

    public byte[] own(String email) {
        return render(previews.findOwn(email), email, profiles.findOwnProfile(email).phone(), false);
    }

    public byte[] publicProfile(long id) {
        return render(previews.findPublic(id), null, null, true);
    }

    public String display(String value, boolean publicCopy) {
        if (value == null) {
            return "";
        }
        String text = Normalizer.normalize(value, Normalizer.Form.NFC);
        if (publicCopy) {
            text = EMAIL.matcher(text).replaceAll("[ẩn liên hệ]");
            text = PHONE.matcher(text).replaceAll("[ẩn liên hệ]");
        }
        return text;
    }

    private byte[] render(Preview preview, String email, String phone, boolean publicCopy) {
        Context context = new Context(Locale.forLanguageTag("vi"));
        context.setVariable("preview", preview);
        context.setVariable("email", email);
        context.setVariable("phone", phone);
        context.setVariable("publicCopy", publicCopy);
        context.setVariable("pdf", this);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            new PdfRendererBuilder()
                    .withHtmlContent(templates.process("profile/pdf", context), null)
                    .useFont(() -> ProfilePdfService.class.getResourceAsStream(FONT), "Liberation Sans")
                    .toStream(output)
                    .run();
        } catch (IOException exception) {
            throw new UncheckedIOException("Không thể xuất hồ sơ PDF.", exception);
        }
        return output.toByteArray();
    }
}
