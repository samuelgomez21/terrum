package com.terrum.mail;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="terrum.mail")
public record TerrumMailProperties(String from, String frontendBaseUrl) {
 public String safeFrom(){ return from==null || from.isBlank() ? "Terrum <no-reply@terrum.local>" : from; }
 public String safeFrontendBaseUrl(){ return frontendBaseUrl==null || frontendBaseUrl.isBlank() ? "http://localhost:8081" : frontendBaseUrl; }
}
