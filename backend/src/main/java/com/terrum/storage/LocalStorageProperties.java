package com.terrum.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "terrum.storage")
public record LocalStorageProperties(
        String localRoot,
        String publicBaseUrl,
        long maxImageSizeBytes,
        long maxPlanSizeBytes
) {
    public LocalStorageProperties {
        if (localRoot == null || localRoot.isBlank()) {
            localRoot = "./storage/uploads";
        }
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) {
            publicBaseUrl = "http://localhost:8080/api/v1/public/media";
        }
        if (maxImageSizeBytes <= 0) {
            maxImageSizeBytes = 5 * 1024 * 1024;
        }
        if (maxPlanSizeBytes <= 0) {
            maxPlanSizeBytes = 10 * 1024 * 1024;
        }
    }
}
