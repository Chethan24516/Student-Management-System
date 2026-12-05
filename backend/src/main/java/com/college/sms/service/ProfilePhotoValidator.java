package com.college.sms.service;

import com.college.sms.exception.ApiException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class ProfilePhotoValidator {

    public PhotoData validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Select a PNG or JPEG image to upload.");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Profile photos must be 5 MB or smaller.");
        }

        try {
            byte[] bytes = file.getBytes();
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                if (input == null) {
                    throw invalidPhoto();
                }
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw invalidPhoto();
                }

                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    String contentType = switch (format) {
                        case "png" -> MediaType.IMAGE_PNG_VALUE;
                        case "jpeg", "jpg" -> MediaType.IMAGE_JPEG_VALUE;
                        default -> throw invalidPhoto();
                    };
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (width < 1 || height < 1 || width > 2048 || height > 2048
                            || (long) width * height > 4_194_304L) {
                        throw new ApiException(HttpStatus.BAD_REQUEST,
                                "Image dimensions must not exceed 2048 by 2048 pixels.");
                    }
                    BufferedImage decoded = reader.read(0);
                    if (decoded == null) {
                        throw invalidPhoto();
                    }
                    return new PhotoData(bytes, contentType);
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException e) {
            throw invalidPhoto();
        }
    }

    private ApiException invalidPhoto() {
        return new ApiException(HttpStatus.BAD_REQUEST, "Upload a valid PNG or JPEG image.");
    }

    public record PhotoData(byte[] bytes, String contentType) {}
}
