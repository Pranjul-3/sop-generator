package com.sopgenerator.export.docx;

import com.sopgenerator.domain.SopMetadata;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFFooter;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTRow;
import org.springframework.stereotype.Component;

/**
 * Fills the cover page, the "Document Version" table, the "Document Revision History" table
 * and the footers. It also removes the template's yellow placeholder highlighting.
 */
@Component
public class MetadataWriter {

    private static final Pattern SOP_NAME = Pattern.compile("<Name of SOP>");
    private static final Pattern SOP_NUMBER = Pattern.compile("<SOP Number here>");
    private static final Pattern CLIENT = Pattern.compile("<Name of Client>");
    private static final Pattern COVER_DATE = Pattern.compile("Date: \\d{1,2}/[A-Za-z]{3}/\\d{4}");
    private static final Pattern FOOTER_REVISION = Pattern.compile("Revision No\\. \\([^)]*\\)");
    private static final Pattern FOOTER_DATE = Pattern.compile("Date: \\d{1,2}-[A-Za-z]{3}-\\d{4}");
    private static final Pattern COPYRIGHT_YEAR = Pattern.compile("(?<=Copyright\\s{0,2}@\\s{0,2})\\d{4}");
    private static final Pattern CLASSIFICATION = Pattern.compile("C1-Restricted\\s*[-–]\\s*Internal");

    private static final String LABEL_ISSUE = "Issue:";
    private static final String LABEL_TITLE = "Document Title";
    private static final String LABEL_REVISION = "Revision Number";
    private static final String LABEL_CLASSIFICATION = "Document Classification";
    private static final String LABEL_EFFECTIVE_DATE = "Effective Date";
    private static final String LABEL_OWNER = "Document Owner";
    private static final String LABEL_APPROVER = "Approved by";
    private static final String REVISION_TABLE_HEADER = "Version";

    public void write(XWPFDocument doc, SopMetadata meta) {
        List<XWPFParagraph> paragraphs = DocxText.allParagraphs(doc);
        for (XWPFParagraph paragraph : paragraphs) {
            if (DocxText.replaceAll(paragraph, SOP_NAME, meta.sopName())) {
                // Long titles wrap; justified alignment would stretch the words.
                paragraph.setAlignment(ParagraphAlignment.LEFT);
            }
            DocxText.replaceAll(paragraph, SOP_NUMBER, meta.sopNumber());
            DocxText.replaceAll(paragraph, CLIENT, meta.clientName());
            DocxText.replaceAll(paragraph, COVER_DATE, "Date: " + DocxFormat.coverDate(documentDate(meta)));
        }
        writeLabelledValues(doc, meta);
        writeRevisionHistory(doc, meta.revisions());
        writeFooters(doc, meta);
        DocxText.allParagraphs(doc).forEach(MetadataWriter::removeHighlight);
    }

    private void writeLabelledValues(XWPFDocument doc, SopMetadata meta) {
        for (XWPFTable table : doc.getTables()) {
            for (XWPFTableRow row : table.getRows()) {
                List<XWPFTableCell> cells = row.getTableCells();
                for (int i = 0; i < cells.size() - 1; i++) {
                    XWPFTableCell value = cells.get(i + 1);
                    switch (cells.get(i).getText().strip()) {
                        case LABEL_ISSUE -> DocxText.setCellText(value, meta.issue());
                        case LABEL_TITLE -> DocxText.setCellText(value, "SOP-" + meta.sopNumber() + " " + meta.sopName());
                        case LABEL_REVISION -> DocxText.setCellText(value, meta.issue());
                        case LABEL_CLASSIFICATION -> DocxText.setCellText(value, meta.classification());
                        case LABEL_EFFECTIVE_DATE -> DocxText.setCellText(value, DocxFormat.tableDate(meta.effectiveDate()));
                        case LABEL_OWNER -> writeSignatory(value, meta.owner());
                        case LABEL_APPROVER -> writeSignatory(value, meta.approver());
                        default -> { }
                    }
                }
            }
        }
    }

    private static void writeSignatory(XWPFTableCell cell, SopMetadata.Signatory signatory) {
        for (XWPFParagraph paragraph : cell.getParagraphs()) {
            String text = paragraph.getText().strip();
            if (text.startsWith("Name:")) {
                DocxText.setText(paragraph, "Name: " + signatory.name());
            } else if (text.startsWith("Title:")) {
                DocxText.setText(paragraph, "Title: " + signatory.title());
            } else if (text.startsWith("Date:")) {
                DocxText.setText(paragraph, "Date: " + DocxFormat.tableDate(signatory.date()));
            }
        }
    }

    private static void writeRevisionHistory(XWPFDocument doc, List<SopMetadata.Revision> revisions) {
        XWPFTable table = doc.getTables().stream()
                .filter(t -> !t.getRows().isEmpty()
                        && t.getRow(0).getCell(0) != null
                        && REVISION_TABLE_HEADER.equals(t.getRow(0).getCell(0).getText().strip()))
                .findFirst()
                .orElse(null);
        if (table == null || table.getRows().size() < 2) {
            return;
        }
        CTRow prototype = (CTRow) table.getRow(1).getCtRow().copy();
        while (table.getRows().size() > 1) {
            table.removeRow(table.getRows().size() - 1);
        }
        for (SopMetadata.Revision revision : revisions) {
            // Append the row XML directly: XWPFTable.addRow copies the XML, which would detach our edits.
            CTRow ctRow = table.getCTTbl().addNewTr();
            ctRow.set(prototype);
            XWPFTableRow row = new XWPFTableRow(ctRow, table);
            List<String> values = List.of(
                    nullToEmpty(revision.version()),
                    DocxFormat.tableDate(revision.date()),
                    nullToEmpty(revision.description()),
                    nullToEmpty(revision.author()));
            for (int i = 0; i < values.size() && i < row.getTableCells().size(); i++) {
                DocxText.setCellText(row.getCell(i), values.get(i));
            }
        }
    }

    private static void writeFooters(XWPFDocument doc, SopMetadata meta) {
        for (XWPFFooter footer : doc.getFooterList()) {
            DocxText.replaceAllDeep(footer, FOOTER_REVISION, "Revision No. (" + meta.issue() + ")");
            DocxText.replaceAllDeep(footer, FOOTER_DATE, "Date: " + DocxFormat.tableDate(documentDate(meta)));
            DocxText.replaceAllDeep(footer, CLASSIFICATION, meta.classification());
            DocxText.replaceAllDeep(footer, COPYRIGHT_YEAR, String.valueOf(documentDate(meta).getYear()));
        }
    }

    /**
     * Date for the cover and footers: the effective date once approved, before that the owner
     * date (when the SOP was prepared). The "Effective Date" row itself stays empty until then.
     */
    private static java.time.LocalDate documentDate(SopMetadata meta) {
        if (meta.effectiveDate() != null) {
            return meta.effectiveDate();
        }
        return meta.owner().date() != null ? meta.owner().date() : java.time.LocalDate.now();
    }

    private static void removeHighlight(XWPFParagraph paragraph) {
        for (XWPFRun run : paragraph.getRuns()) {
            if (run.getCTR().isSetRPr() && run.getCTR().getRPr().sizeOfHighlightArray() > 0) {
                for (int i = run.getCTR().getRPr().sizeOfHighlightArray() - 1; i >= 0; i--) {
                    run.getCTR().getRPr().removeHighlight(i);
                }
            }
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
