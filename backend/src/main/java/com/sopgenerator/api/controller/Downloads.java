package com.sopgenerator.api.controller;

import com.sopgenerator.export.ExportedFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

/** A file download response. */
final class Downloads {

    private Downloads() {}

    static ResponseEntity<byte[]> of(ExportedFile file) {
        return ResponseEntity.ok()
                .contentType(file.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content());
    }
}
