package com.sopgenerator.export.docx;

import java.math.BigInteger;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.xmlbeans.XmlCursor;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTDecimalNumber;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTNumPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;

/**
 * Inserts paragraphs before an anchor paragraph, reusing paragraph properties copied from
 * the template so headings and bullets look exactly like the original.
 */
final class ParagraphFactory {

    private static final int INDENT_STEP = 360;

    private final XWPFDocument doc;
    private final XWPFParagraph anchor;
    private final CTPPr headingProps;
    private final CTPPr bulletProps;
    private final CTPPr bodyProps;

    ParagraphFactory(XWPFDocument doc, XWPFParagraph anchor, CTPPr headingProps, CTPPr bulletProps, CTPPr bodyProps) {
        this.doc = doc;
        this.anchor = anchor;
        this.headingProps = headingProps;
        this.bulletProps = bulletProps;
        this.bodyProps = bodyProps;
    }

    void heading(String text) {
        XWPFParagraph paragraph = insert(headingProps);
        XWPFRun run = styledRun(paragraph);
        run.setColor(DocxFormat.HEADING_COLOR);
        run.setText(text);
    }

    void bullet(String text, int level) {
        bullet(null, text, level);
    }

    /** A bullet with an optional bold lead-in, for example "Term – definition". */
    void bullet(String boldLead, String text, int level) {
        XWPFParagraph paragraph = insert(bulletProps);
        CTPPr props = paragraph.getCTP().getPPr();
        if (level > 0 && props != null && props.isSetNumPr()) {
            CTNumPr numPr = props.getNumPr();
            CTDecimalNumber ilvl = numPr.isSetIlvl() ? numPr.getIlvl() : numPr.addNewIlvl();
            ilvl.setVal(BigInteger.valueOf(level));
        }
        writeLeadAndText(paragraph, boldLead, text);
    }

    /** A left-aligned bullet, so long unbreakable text such as URLs is not stretched by justification. */
    void link(String title, String url) {
        XWPFParagraph paragraph = insert(bulletProps);
        paragraph.setAlignment(ParagraphAlignment.LEFT);
        writeLeadAndText(paragraph, title, url);
    }

    void text(String text, boolean bold) {
        XWPFRun run = styledRun(insert(bodyProps));
        run.setBold(bold);
        run.setText(text);
    }

    /** A numbered item with a hanging indent, for example "1. Sign in to..." */
    void numbered(String label, String text, int level) {
        XWPFParagraph paragraph = insert(bodyProps);
        paragraph.setIndentationLeft(INDENT_STEP * (level + 1));
        paragraph.setIndentationHanging(INDENT_STEP);
        writeLeadAndText(paragraph, label + "\t", text);
    }

    void caution(String text, int level) {
        XWPFParagraph paragraph = insert(bodyProps);
        paragraph.setIndentationLeft(INDENT_STEP * (level + 1));
        XWPFRun lead = styledRun(paragraph);
        lead.setBold(true);
        lead.setColor(DocxFormat.HEADING_COLOR);
        lead.setText("Caution: ");
        XWPFRun body = styledRun(paragraph);
        body.setItalic(true);
        body.setText(text);
    }

    private void writeLeadAndText(XWPFParagraph paragraph, String boldLead, String text) {
        if (boldLead != null && !boldLead.isBlank()) {
            XWPFRun lead = styledRun(paragraph);
            lead.setBold(true);
            lead.setText(boldLead);
        }
        styledRun(paragraph).setText(text == null ? "" : text);
    }

    private XWPFParagraph insert(CTPPr props) {
        try (XmlCursor cursor = anchor.getCTP().newCursor()) {
            XWPFParagraph paragraph = doc.insertNewParagraph(cursor);
            if (props != null) {
                paragraph.getCTP().setPPr((CTPPr) props.copy());
            }
            return paragraph;
        }
    }

    private static XWPFRun styledRun(XWPFParagraph paragraph) {
        XWPFRun run = paragraph.createRun();
        run.setFontFamily(DocxFormat.FONT);
        run.setFontSize(DocxFormat.BODY_FONT_SIZE);
        return run;
    }
}
