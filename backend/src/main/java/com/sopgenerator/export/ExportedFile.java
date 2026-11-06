package com.sopgenerator.export;

import org.springframework.http.MediaType;

public record ExportedFile(String fileName, MediaType mediaType, byte[] content) {}
