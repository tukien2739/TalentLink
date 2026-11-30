package com.example.talentlink.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import com.example.talentlink.dto.CompanyProfileForm;
import com.example.talentlink.exception.ResourceNotFoundException;
import com.example.talentlink.repository.CompanyProfileRepository;
import com.example.talentlink.repository.CompanyProfileRepository.LogoReference;
import com.example.talentlink.validation.CompanyLogoImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CompanyProfileServiceTest {

    private static final String EMAIL = "partner@example.test";
    private static final String OLD_KEY = "4a060052-af7e-4a66-be10-03d128e8832c.png";
    private static final CompanyProfileForm FORM = new CompanyProfileForm("Example", null, null, null, null, null);
    private static final CompanyLogoImage IMAGE = new CompanyLogoImage(new byte[]{1, 2, 3}, "png");

    @TempDir
    Path directory;

    private final CompanyProfileRepository repository = mock(CompanyProfileRepository.class);

    @BeforeEach
    void beginSynchronization() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearSynchronization() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void keepsOldLogoUntilCommitAndRemovesItAfterCommit() throws Exception {
        Path old = Files.write(directory.resolve(OLD_KEY), new byte[]{4});
        when(repository.lockOwnLogo(EMAIL, true)).thenReturn(Optional.of(new LogoReference(OLD_KEY)));
        when(repository.updateOwn(eq(EMAIL), eq(FORM), anyString())).thenReturn(1);
        new CompanyProfileService(repository, directory).update(EMAIL, FORM, IMAGE);
        assertThat(old).exists();
        complete(TransactionSynchronization.STATUS_COMMITTED);
        assertThat(old).doesNotExist();
        try (var files = Files.list(directory)) {
            assertThat(files.toList()).hasSize(1);
        }
    }

    @Test
    void preservesOldLogoAndCleansNewFileAfterRejectedWrite() throws Exception {
        Path old = Files.write(directory.resolve(OLD_KEY), new byte[]{4});
        when(repository.lockOwnLogo(EMAIL, true)).thenReturn(Optional.of(new LogoReference(OLD_KEY)));
        var service = new CompanyProfileService(repository, directory);
        assertThatThrownBy(() -> service.update(EMAIL, FORM, IMAGE)).isInstanceOf(ResourceNotFoundException.class);
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        try (var files = Files.list(directory)) {
            assertThat(files.toList()).containsExactly(old);
        }
    }

    @Test
    void rejectsStoredPathOutsideLogoKeyFormat() {
        when(repository.lockOwnLogo(EMAIL, false)).thenReturn(Optional.of(new LogoReference("../secret.png")));
        assertThatThrownBy(() -> new CompanyProfileService(repository, directory).readLogo(EMAIL))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private static void complete(int status) {
        TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCompletion(status));
    }
}
