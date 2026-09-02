package com.terrum.projects.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

class MediaContentValidatorTest {

    private MediaContentValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MediaContentValidator();
    }

    @Test
    void detectMimeType_ValidJpeg_ReturnsImageJpeg() throws IOException {
        MultipartFile file = mockFile(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00});
        assertThat(validator.detectMimeType(file)).isEqualTo("image/jpeg");
    }

    @Test
    void detectMimeType_ValidPng_ReturnsImagePng() throws IOException {
        MultipartFile file = mockFile(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x00});
        assertThat(validator.detectMimeType(file)).isEqualTo("image/png");
    }

    @Test
    void detectMimeType_ValidPdf_ReturnsApplicationPdf() throws IOException {
        MultipartFile file = mockFile(new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x34, 0x00, 0x00, 0x00, 0x00}); // %PDF-1.4
        assertThat(validator.detectMimeType(file)).isEqualTo("application/pdf");
    }

    @Test
    void detectMimeType_ValidWebp_ReturnsImageWebp() throws IOException {
        MultipartFile file = mockFile(new byte[]{0x52, 0x49, 0x46, 0x46, 0x00, 0x00, 0x00, 0x00, 0x57, 0x45, 0x42, 0x50, 0x00});
        assertThat(validator.detectMimeType(file)).isEqualTo("image/webp");
    }

    @Test
    void detectMimeType_InvalidRandomBytes_ReturnsUnknown() throws IOException {
        MultipartFile file = mockFile(new byte[]{0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0A, 0x0B});
        assertThat(validator.detectMimeType(file)).isEqualTo("unknown");
    }

    @Test
    void detectMimeType_TruncatedSignature_ReturnsUnknown() throws IOException {
        MultipartFile file = mockFile(new byte[]{(byte) 0x89, 0x50, 0x4E}); // Truncated PNG
        assertThat(validator.detectMimeType(file)).isEqualTo("unknown");
    }

    @Test
    void detectMimeType_EmptyFile_ReturnsUnknown() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(true);
        assertThat(validator.detectMimeType(file)).isEqualTo("unknown");
    }

    private MultipartFile mockFile(byte[] content) throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(content));
        return file;
    }
}
