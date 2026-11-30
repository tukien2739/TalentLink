package com.example.talentlink.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;

import com.example.talentlink.dto.CompanyProfileForm;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.repository.CompanyProfileRepository;
import com.example.talentlink.repository.CompanyProfileRepository.Company;
import com.example.talentlink.validation.CompanyLogoImage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class CompanyProfileService {

    private static final Logger LOG = LoggerFactory.getLogger(CompanyProfileService.class);
    private static final Pattern LOGO_KEY = Pattern.compile(
            "[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png)");

    private final CompanyProfileRepository companies;
    private final Path directory;

    public CompanyProfileService(CompanyProfileRepository companies,
            @Value("${talentlink.company-logos.directory}") Path directory) {
        this.companies = companies;
        this.directory = directory.toAbsolutePath().normalize();
    }

    public Company findOwn(String email) {
        return companies.findOwn(email).orElseThrow(CompanyProfileService::missingCompany);
    }

    @Transactional(rollbackFor = IOException.class)
    public void update(String email, CompanyProfileForm form, CompanyLogoImage image) throws IOException {
        var previous = companies.lockOwnLogo(email, true).orElseThrow(CompanyProfileService::missingCompany);
        String newKey = image == null ? null : store(image, previous.key());
        if (companies.updateOwn(email, form, newKey) != 1) {
            throw missingCompany();
        }
    }

    @Transactional(rollbackFor = IOException.class)
    public Logo readLogo(String email) throws IOException {
        String key = companies.lockOwnLogo(email, false).orElseThrow(CompanyProfileService::missingCompany).key();
        Path path = logoPath(key);
        try (var input = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = input.readNBytes(CompanyLogoImage.MAX_BYTES + 1);
            if (bytes.length == 0 || bytes.length > CompanyLogoImage.MAX_BYTES) {
                throw new ResourceNotFoundException("Company logo is unavailable");
            }
            return new Logo(bytes, key.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG);
        } catch (NoSuchFileException error) {
            throw new ResourceNotFoundException("Company logo is unavailable");
        }
    }

    private String store(CompanyLogoImage image, String previousKey) throws IOException {
        Path previous = previousKey == null ? null : logoPath(previousKey);
        String key = UUID.randomUUID() + "." + image.extension();
        Path file = logoPath(key);
        Files.createDirectories(directory);
        try (var output = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        delete(file);
                    } else if (status == STATUS_COMMITTED && previous != null) {
                        delete(previous);
                    }
                }
            });
            output.write(image.bytes());
        }
        return key;
    }

    private Path logoPath(String key) {
        if (key == null || !LOGO_KEY.matcher(key).matches()) {
            throw new ResourceNotFoundException("Company logo is unavailable");
        }
        return directory.resolve(key);
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException error) {
            LOG.warn("Could not clean up an unreferenced company logo", error);
        }
    }

    private static ResourceNotFoundException missingCompany() {
        return new ResourceNotFoundException("Partner company does not exist");
    }

    public record Logo(byte[] bytes, MediaType mediaType) {}
}
