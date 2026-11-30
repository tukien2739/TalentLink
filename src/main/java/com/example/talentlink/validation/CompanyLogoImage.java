package com.example.talentlink.validation;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.web.multipart.MultipartFile;

public record CompanyLogoImage(byte[] bytes, String extension) {

    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;
    private static final long MAX_PIXELS = 8_000_000;

    public static CompanyLogoImage read(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new InvalidLogo("Chọn ảnh JPG hoặc PNG có dung lượng tối đa 2 MB.");
        }
        byte[] bytes;
        try (var stream = file.getInputStream()) {
            bytes = stream.readNBytes(MAX_BYTES + 1);
        }
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new InvalidLogo("Chọn ảnh JPG hoặc PNG có dung lượng tối đa 2 MB.");
        }

        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw invalidImage();
            }
            var reader = readers.next();
            try {
                String extension = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg" -> "jpg";
                    case "png" -> "png";
                    default -> throw invalidImage();
                };
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_DIMENSION || height > MAX_DIMENSION || (long) width * height > MAX_PIXELS) {
                    throw new InvalidLogo("Ảnh tối đa 4096 pixel mỗi chiều và 8 megapixel.");
                }
                reader.addIIOReadWarningListener((source, warning) -> {
                    throw invalidImage();
                });
                reader.read(0);
                return new CompanyLogoImage(bytes, extension);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IndexOutOfBoundsException error) {
            throw invalidImage();
        }
    }

    private static InvalidLogo invalidImage() {
        return new InvalidLogo("Tệp phải là ảnh JPG hoặc PNG hợp lệ.");
    }
    public static final class InvalidLogo extends IllegalArgumentException {
        private InvalidLogo(String message) {
            super(message);
        }
    }
}
