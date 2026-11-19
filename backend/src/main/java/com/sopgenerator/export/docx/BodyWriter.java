package com.sopgenerator.export.docx;

import com.sopgenerator.config.ExportProperties;
import com.sopgenerator.domain.SopContent;
import java.util.List;
import java.util.function.Predicate;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.springframework.stereotype.Component;

/**
 * Replaces the template's guidance sections (from the "Purpose" heading up to
 * "***End of Document***") with the generated content, using the template's own formatting.
 */
@Component
public class BodyWriter {

    private static final String FIRST_HEADING = "Purpose";
    private static final String HEADING_STYLE = "Heading1";
    private static final String BULLET_STYLE = "ListParagraph";
    private static final String END_MARKER = "End of Document";
    private static final String BODY_PROTOTYPE_TEXT = "Indicate the Key Performance";
    private static final String NOT_APPLICABLE = "Not applicable.";
    private static final String DOES_NOT_APPLY = "This SOP does not apply to:";
    private static final String DASH = " – ";

    private final List<String> standardReferences;

    public BodyWriter(ExportProperties properties) {
        this.standardReferences = properties.standardReferences();
    }

    public void write(XWPFDocument doc, SopContent content) {
        List<IBodyElement> elements = doc.getBodyElements();
        int start = indexOf(elements, 0, p -> HEADING_STYLE.equals(p.getStyle()) && p.getText().strip().equals(FIRST_HEADING));
        int end = indexOf(elements, start, p -> p.getText().contains(END_MARKER));

        CTPPr headingProps = propsOf((XWPFParagraph) elements.get(start));
        CTPPr bulletProps = propsOf(paragraphAfter(elements, start, p -> BULLET_STYLE.equals(p.getStyle())
                && p.getCTP().getPPr() != null && p.getCTP().getPPr().isSetNumPr()));
        CTPPr bodyProps = propsOf(paragraphAfter(elements, start, p -> p.getText().startsWith(BODY_PROTOTYPE_TEXT)));
        XWPFParagraph anchor = (XWPFParagraph) elements.get(end);

        for (int i = end - 1; i >= start; i--) {
            doc.removeBodyElement(i);
        }
        writeSections(new ParagraphFactory(doc, anchor, headingProps, bulletProps, bodyProps), content);
    }

    private void writeSections(ParagraphFactory out, SopContent c) {
        section(out, SopSection.PURPOSE, c.purpose());

        out.heading(SopSection.SCOPE.title());
        bullets(out, c.scope().appliesTo());
        if (!c.scope().doesNotApplyTo().isEmpty()) {
            out.text(DOES_NOT_APPLY, true);
            c.scope().doesNotApplyTo().forEach(item -> out.bullet(item, 0));
        }

        out.heading(SopSection.DEFINITIONS.title());
        if (c.definitions().isEmpty()) {
            out.bullet(NOT_APPLICABLE, 0);
        }
        // Always A→Z in the document, even if terms were added out of order while editing.
        SopContent.sortedByTerm(c.definitions()).forEach(d -> out.bullet(d.term() + DASH, d.definition(), 0));

        out.heading(SopSection.RESPONSIBILITIES.title());
        if (c.responsibilities().isEmpty()) {
            out.bullet(NOT_APPLICABLE, 0);
        }
        for (SopContent.Responsibility responsibility : c.responsibilities()) {
            out.bullet(responsibility.role(), "", 0);
            responsibility.tasks().forEach(task -> out.bullet(task, 1));
        }

        section(out, SopSection.HEALTH_SAFETY, c.healthSafety());
        section(out, SopSection.EQUIPMENT, c.equipment());
        section(out, SopSection.TRAINING, c.training());
        section(out, SopSection.ACCESS, c.access());
        section(out, SopSection.TIMEFRAME, c.timeframe());

        out.heading(SopSection.PROCEDURE.title());
        writeProcedure(out, c.procedure());

        section(out, SopSection.QUALITY, c.qualityControl());
        section(out, SopSection.DEVIATIONS, c.deviations());

        out.heading(SopSection.METRICS.title());
        if (c.metrics().isEmpty()) {
            out.bullet(NOT_APPLICABLE, 0);
        }
        c.metrics().forEach(m -> out.bullet(m.kpi() + DASH, "Reporting frequency: " + m.frequency(), 0));

        section(out, SopSection.FORMS, c.forms());

        out.heading(SopSection.INTERNAL_EXTERNAL_REFERENCES.title());
        if (c.references().isEmpty()) {
            out.bullet(NOT_APPLICABLE, 0);
        }
        c.references().forEach(r -> out.link(r.title() + DASH, r.url()));

        section(out, SopSection.REFERENCES, standardReferences);
    }

    private static void writeProcedure(ParagraphFactory out, List<SopContent.ProcedureSection> sections) {
        for (int s = 0; s < sections.size(); s++) {
            SopContent.ProcedureSection section = sections.get(s);
            out.text((s + 1) + ". " + section.title(), true);
            List<SopContent.ProcedureStep> steps = section.steps();
            for (int i = 0; i < steps.size(); i++) {
                SopContent.ProcedureStep step = steps.get(i);
                out.numbered((s + 1) + "." + (i + 1), step.text(), 0);
                for (int k = 0; k < step.substeps().size(); k++) {
                    out.numbered(String.valueOf((char) ('a' + k % 26)) + ".", step.substeps().get(k), 1);
                }
                if (step.caution() != null && !step.caution().isBlank()) {
                    out.caution(step.caution(), 1);
                }
            }
        }
    }

    private static void section(ParagraphFactory out, SopSection section, List<String> items) {
        out.heading(section.title());
        bullets(out, items);
    }

    private static void bullets(ParagraphFactory out, List<String> items) {
        if (items.isEmpty()) {
            out.bullet(NOT_APPLICABLE, 0);
        }
        items.forEach(item -> out.bullet(item, 0));
    }

    private static CTPPr propsOf(XWPFParagraph paragraph) {
        if (paragraph == null || paragraph.getCTP().getPPr() == null) {
            return null;
        }
        CTPPr props = (CTPPr) paragraph.getCTP().getPPr().copy();
        if (props.isSetRPr()) {
            props.unsetRPr();
        }
        return props;
    }

    private static int indexOf(List<IBodyElement> elements, int from, Predicate<XWPFParagraph> match) {
        for (int i = from; i < elements.size(); i++) {
            if (elements.get(i) instanceof XWPFParagraph p && match.test(p)) {
                return i;
            }
        }
        throw new IllegalStateException("SOP template structure not recognised");
    }

    private static XWPFParagraph paragraphAfter(List<IBodyElement> elements, int from, Predicate<XWPFParagraph> match) {
        for (int i = from; i < elements.size(); i++) {
            if (elements.get(i) instanceof XWPFParagraph p && match.test(p)) {
                return p;
            }
        }
        return null;
    }
}
