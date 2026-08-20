package com.terrum.storage;

public record StoredFile(
        String storageKey,
        String publicUrl
) {
}
