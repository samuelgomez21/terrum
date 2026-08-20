package com.terrum.storage;

import org.springframework.core.io.Resource;

public record StoredResource(Resource resource, String contentType) {
}
