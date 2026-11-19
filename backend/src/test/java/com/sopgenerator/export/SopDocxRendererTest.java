package com.sopgenerator.export;

import static org.assertj.core.api.Assertions.assertThat;

import com.sopgenerator.SampleSop;
import com.sopgenerator.config.ExportProperties;
import com.sopgenerator.export.docx.BodyWriter;
import com.sopgenerator.export.docx.DocxText;
import com.sopgenerator.export.docx.MetadataWriter;
import com.sopgenerator.export.docx.SopDocxRenderer;
import com.sopgenerator.export.docx.TableOfContentsWriter;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class SopDocxRendererTest {

    private final ExportProperties properties = new ExportProperties(
            new ClassPathResource("templates/sop-template.docx"), "http://localhost:3000", Duration.ofSeconds(5),
            List.of("malomatia - SOP Process_v0.4_2012201801"));

    private final SopDocxRenderer renderer = new SopDocxRenderer(properties, new MetadataWriter(),
            new BodyWriter(properties), new TableOfContentsWriter());

    @Test
    void rendersMetadataAndSectionsIntoTemplate() throws Exception {
        byte[] docx = renderer.render(SampleSop.create());

        String outDir = System.getProperty("sop.render.out");
        if (outDir != null) {
            Files.write(Path.of(outDir, "sample-sop.docx"), docx);
        }

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            String body = DocxText.allParagraphs(doc).stream().map(XWPFParagraph::getText)
                    .collect(Collectors.joining("\n"));
            String footers = doc.getFooterList().stream()
                    .flatMap(f -> DocxText.deepTexts(f).stream())
                    .collect(Collectors.joining("\n"));

            assertThat(body).contains("Reset User MFA Methods", "Code (SOP - 042)", "Example Client",
                    "Date: 05/Nov/2026", "05-Nov-2026", "Name: Owner Name", "Initial draft",
                    "Sign in to the Microsoft Entra admin center.", "Confirm the user's identity first.",
                    "Requests completed within SLA", "malomatia - SOP Process_v0.4_2012201801",
                    "End of Document");
            assertThat(body).doesNotContain("<Name of SOP>", "<SOP Number here>", "<Name of Client>",
                    "Writing Style", "A brief description of the purpose", "Mohiuddin");
            assertThat(footers).contains("Revision No. (1.0)", "Date: 05-Nov-2026").doesNotContain("2018 ", "(0.4)");
        }
    }

    @Test
    void rendersUnapprovedSopWithoutEffectiveDate() throws Exception {
        var sample = SampleSop.create();
        var m = sample.metadata();
        var unapproved = new com.sopgenerator.domain.SopDocument(new com.sopgenerator.domain.SopMetadata(
                m.sopName(), m.sopNumber(), m.clientName(), m.issue(), null, m.classification(), m.owner(),
                com.sopgenerator.domain.SopMetadata.Signatory.EMPTY, m.revisions(), m.category(), m.subcategory()),
                sample.content());

        byte[] docx = renderer.render(unapproved);

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docx))) {
            String body = DocxText.allParagraphs(doc).stream().map(XWPFParagraph::getText)
                    .collect(Collectors.joining("\n"));
            // Cover falls back to the owner date (05 Nov 2026) while there is no effective date.
            assertThat(body).contains("Date: 05/Nov/2026");
        }
    }
}
