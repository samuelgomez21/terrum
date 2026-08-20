package com.terrum.projects.service;

import com.terrum.projects.repository.ProjectRepository;
import java.text.Normalizer;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ProjectSlugService {

    private static final int MAX_SLUG_LENGTH = 180;
    private static final String DEFAULT_SLUG_BASE = "proyecto-terrum";

    private final ProjectRepository projectRepository;

    public ProjectSlugService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public String generateUniqueSlug(String value) {
        String baseSlug = toSlug(value);
        String candidate = baseSlug;
        int suffix = 2;

        while (projectRepository.existsBySlug(candidate)) {
            String suffixText = "-" + suffix;
            candidate = truncate(baseSlug, MAX_SLUG_LENGTH - suffixText.length()) + suffixText;
            suffix++;
        }

        return candidate;
    }

    String toSlug(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("(^-|-$)", "");

        String slug = normalized.isBlank() ? DEFAULT_SLUG_BASE : normalized;
        return truncate(slug, MAX_SLUG_LENGTH).replaceAll("-$", "");
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
