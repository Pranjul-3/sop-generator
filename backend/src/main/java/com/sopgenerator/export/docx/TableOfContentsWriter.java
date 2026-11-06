package com.sopgenerator.export.docx;

import java.util.List;
import java.util.regex.Pattern;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Component;

/**
 * Removes the guidance-only "Writing Style" entry from the table of contents, renumbers the
 * remaining entries, and asks Word to refresh fields (page numbers) when the file is opened.
 */
@Component
public class TableOfContentsWriter {

    private static final String TOC_STYLE = "TOC1";
    private static final String REMOVED_ENTRY = "Writing Style";
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    public void write(XWPFDocument doc) {
        List<XWPFParagraph> entries = doc.getParagraphs().stream()
                .filter(p -> TOC_STYLE.equals(p.getStyle()))
                .toList();
        for (XWPFParagraph entry : entries) {
            if (entry.getText().contains(REMOVED_ENTRY) && !hasField(entry)) {
                doc.removeBodyElement(doc.getPosOfParagraph(entry));
            }
        }
        int number = 1;
        for (XWPFParagraph entry : doc.getParagraphs()) {
            if (TOC_STYLE.equals(entry.getStyle())) {
                renumber(entry, number++);
            }
        }
        doc.enforceUpdateFields();
    }

    private static void renumber(XWPFParagraph entry, int number) {
        for (XWPFRun run : entry.getRuns()) {
            String text = DocxText.textOf(run).strip();
            if (!text.isEmpty()) {
                if (NUMBER.matcher(text).matches()) {
                    DocxText.setRunText(run, String.valueOf(number));
                }
                return;
            }
        }
    }

    private static boolean hasField(XWPFParagraph paragraph) {
        return paragraph.getCTP().xmlText().contains("fldChar");
    }
}
