package com.sopgenerator.export.docx;

import com.sopgenerator.common.AppException;
import com.sopgenerator.common.ErrorCode;
import com.sopgenerator.config.ExportProperties;
import com.sopgenerator.domain.SopDocument;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Renders an {@link SopDocument} into the SOP Word template. */
@Component
public class SopDocxRenderer {

    private final Resource template;
    private final MetadataWriter metadataWriter;
    private final BodyWriter bodyWriter;
    private final TableOfContentsWriter tocWriter;

    public SopDocxRenderer(ExportProperties properties, MetadataWriter metadataWriter,
                           BodyWriter bodyWriter, TableOfContentsWriter tocWriter) {
        this.template = properties.template();
        this.metadataWriter = metadataWriter;
        this.bodyWriter = bodyWriter;
        this.tocWriter = tocWriter;
    }

    public byte[] render(SopDocument sop) {
        try (InputStream in = template.getInputStream();
             XWPFDocument doc = new XWPFDocument(in);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            metadataWriter.write(doc, sop.metadata());
            bodyWriter.write(doc, sop.content());
            tocWriter.write(doc);
            doc.write(out);
            return out.toByteArray();
        } catch (IOException | RuntimeException ex) {
            throw new AppException(ErrorCode.EXPORT_FAILED, "DOCX rendering failed: " + ex.getMessage(), ex);
        }
    }
}
