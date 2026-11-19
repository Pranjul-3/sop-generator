package com.sopgenerator.export;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import java.util.Arrays;
import org.springframework.http.MediaType;

public enum ExportFormat {
    DOCX("docx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")),
    PDF("pdf", MediaType.APPLICATION_PDF);

    private final String extension;
    private final MediaType mediaType;

    ExportFormat(String extension, MediaType mediaType) {
        this.extension = extension;
        this.mediaType = mediaType;
    }

    /** "docx" or "pdf" (any case); anything else is a validation error. */
    public static ExportFormat from(String extension) {
        return Arrays.stream(values())
                .filter(format -> format.extension.equalsIgnoreCase(extension))
                .findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.VALIDATION_FAILED, "Unknown export format " + extension));
    }

    public String extension() {
        return extension;
    }

    public MediaType mediaType() {
        return mediaType;
    }
}
