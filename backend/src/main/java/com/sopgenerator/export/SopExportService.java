package com.sopgenerator.export;

import com.sopgenerator.domain.SopDocument;
import com.sopgenerator.domain.SopMetadata;
import com.sopgenerator.export.docx.SopDocxRenderer;
import org.springframework.stereotype.Service;

/** Produces downloadable SOP files. PDF is always converted from the rendered DOCX. */
@Service
public class SopExportService {

    private static final int MAX_NAME_LENGTH = 60;

    private final SopDocxRenderer docxRenderer;
    private final PdfConverter pdfConverter;

    public SopExportService(SopDocxRenderer docxRenderer, PdfConverter pdfConverter) {
        this.docxRenderer = docxRenderer;
        this.pdfConverter = pdfConverter;
    }

    public ExportedFile export(SopDocument sop, ExportFormat format) {
        byte[] docx = docxRenderer.render(sop);
        byte[] content = format == ExportFormat.PDF ? pdfConverter.toPdf(docx) : docx;
        return new ExportedFile(fileName(sop.metadata(), format), format.mediaType(), content);
    }

    static String fileName(SopMetadata meta, ExportFormat format) {
        String name = sanitize(meta.sopName());
        if (name.length() > MAX_NAME_LENGTH) {
            name = name.substring(0, MAX_NAME_LENGTH).replaceAll("-+$", "");
        }
        return "SOP-" + sanitize(meta.sopNumber()) + "_" + name + "_v" + sanitize(meta.issue()) + "." + format.extension();
    }

    private static String sanitize(String value) {
        return value.strip().replaceAll("[^A-Za-z0-9.-]+", "-").replaceAll("(^-+|-+$)", "");
    }
}
