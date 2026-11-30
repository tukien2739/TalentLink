package com.example.talentlink.validation;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompanyLogoImageTest {

    @Test
    void detectsContentRegardlessOfClientNameOrType() throws IOException {
        assertThat(CompanyLogoImage.read(file(image("png", 4))).extension()).isEqualTo("png");
        assertThat(CompanyLogoImage.read(file(image("jpeg", 4))).extension()).isEqualTo("jpg");
    }

    @Test
    void acceptsExactlyTwoMegabytesAndRejectsOneByteMore() throws IOException {
        byte[] png = image("png", 4);
        int limit = CompanyLogoImage.MAX_BYTES;
        assertThat(CompanyLogoImage.read(file(Arrays.copyOf(png, limit))).bytes()).hasSize(limit);
        assertThatThrownBy(() -> CompanyLogoImage.read(file(Arrays.copyOf(png, limit + 1))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("2 MB");
    }

    @Test
    void rejectsEmptyFakeUnsupportedAndTruncatedImages() throws IOException {
        byte[] png = image("png", 4);
        byte[] jpeg = image("jpeg", 4);
        for (byte[] bad : new byte[][]{new byte[0], "<html>".getBytes(), image("gif", 4),
                Arrays.copyOf(png, 24), Arrays.copyOf(jpeg, jpeg.length - 2)}) {
            assertThatThrownBy(() -> CompanyLogoImage.read(file(bad))).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void rejectsUnboundedImageDimensionsBeforeDecoding() throws IOException {
        assertThatThrownBy(() -> CompanyLogoImage.read(file(image("png", 4097))))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("4096 pixel");
    }

    private static byte[] image(String format, int width) throws IOException {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 4, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }

    private static MockMultipartFile file(byte[] bytes) {
        return new MockMultipartFile("logo", "../../untrusted.png", "image/png", bytes);
    }
}
