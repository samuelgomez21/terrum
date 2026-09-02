package com.terrum.projects.service;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class MediaContentValidator {

    private static final byte[] JPEG_SIGNATURE = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_SIGNATURE = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] PDF_SIGNATURE = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}; // %PDF-
    private static final byte[] WEBP_RIFF = new byte[]{0x52, 0x49, 0x46, 0x46}; // RIFF
    private static final byte[] WEBP_WEBP = new byte[]{0x57, 0x45, 0x42, 0x50}; // WEBP

    public String detectMimeType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "unknown";
        }

        byte[] header = new byte[16];
        try (InputStream is = file.getInputStream()) {
            int readBytes = is.read(header);
            if (readBytes < 12) {
                return "unknown";
            }
        } catch (IOException e) {
            return "unknown";
        }

        if (startsWith(header, JPEG_SIGNATURE)) {
            return "image/jpeg";
        }
        
        if (startsWith(header, PNG_SIGNATURE)) {
            return "image/png";
        }

        if (startsWith(header, PDF_SIGNATURE)) {
            return "application/pdf";
        }

        if (startsWith(header, WEBP_RIFF) && matchesAtOffset(header, WEBP_WEBP, 8)) {
            return "image/webp";
        }

        return "unknown";
    }

    private boolean startsWith(byte[] data, byte[] signature) {
        if (data == null || data.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (data[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesAtOffset(byte[] data, byte[] signature, int offset) {
        if (data == null || data.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (data[offset + i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
