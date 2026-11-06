package com.sopgenerator.export.docx;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.poi.xwpf.usermodel.IBody;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFHeaderFooter;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.xmlbeans.XmlCursor;
import org.apache.xmlbeans.XmlObject;

/**
 * Text helpers for Word documents. Word often splits one visible word across several runs,
 * so replacements match across runs and keep the formatting of the first matched run.
 * Field runs (page numbers) are left alone.
 */
public final class DocxText {

    private static final String NS =
            "declare namespace w='http://schemas.openxmlformats.org/wordprocessingml/2006/main' ";

    /** One editable piece of text (a run, or a raw w:t node). */
    private interface TextSlot {
        String get();

        void set(String text);
    }

    private DocxText() {}

    /** All paragraphs in a body, including those inside (nested) tables. */
    public static List<XWPFParagraph> allParagraphs(IBody body) {
        List<XWPFParagraph> result = new ArrayList<>();
        for (IBodyElement element : body.getBodyElements()) {
            if (element instanceof XWPFParagraph paragraph) {
                result.add(paragraph);
            } else if (element instanceof XWPFTable table) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        result.addAll(allParagraphs(cell));
                    }
                }
            }
        }
        return result;
    }

    /**
     * Replaces text in every paragraph of a header or footer, including paragraphs inside
     * text boxes. POI does not model these (they sit in mc:AlternateContent), so this edits
     * the w:t nodes directly.
     */
    public static void replaceAllDeep(XWPFHeaderFooter part, Pattern pattern, String replacement) {
        for (XmlObject paragraph : part._getHdrFtr().selectPath(NS + "$this//w:p")) {
            if (paragraph.selectPath(NS + "$this//w:txbxContent").length == 0) {
                replace(xmlSlots(paragraph), pattern, match -> replacement);
            }
        }
    }

    /** The visible text of every leaf paragraph in a header or footer, including text boxes. */
    public static List<String> deepTexts(XWPFHeaderFooter part) {
        List<String> result = new ArrayList<>();
        for (XmlObject paragraph : part._getHdrFtr().selectPath(NS + "$this//w:p")) {
            if (paragraph.selectPath(NS + "$this//w:txbxContent").length == 0) {
                result.add(String.join("", xmlSlots(paragraph).stream().map(TextSlot::get).toList()));
            }
        }
        return result;
    }

    public static boolean replaceAll(XWPFParagraph paragraph, Pattern pattern, String replacement) {
        return replaceAll(paragraph, pattern, match -> replacement);
    }

    /** Replaces every match in the paragraph. Returns true when anything changed. */
    public static boolean replaceAll(XWPFParagraph paragraph, Pattern pattern, Function<MatchResult, String> replacer) {
        List<TextSlot> slots = paragraph.getRuns().stream().map(DocxText::runSlot).toList();
        return replace(slots, pattern, replacer);
    }

    /** Replaces the whole paragraph's text, keeping the first run's formatting. */
    public static void setText(XWPFParagraph paragraph, String text) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs.isEmpty()) {
            paragraph.createRun().setText(text);
            return;
        }
        setRunText(runs.get(0), text);
        for (int i = runs.size() - 1; i >= 1; i--) {
            paragraph.removeRun(i);
        }
    }

    /** Keeps only the first paragraph of the cell and sets its text. */
    public static void setCellText(XWPFTableCell cell, String text) {
        for (int i = cell.getParagraphs().size() - 1; i >= 1; i--) {
            cell.removeParagraph(i);
        }
        setText(cell.getParagraphs().get(0), text);
    }

    public static String textOf(XWPFRun run) {
        String text = run.text();
        return text == null ? "" : text;
    }

    public static void setRunText(XWPFRun run, String text) {
        for (int i = run.getCTR().sizeOfTArray() - 1; i >= 0; i--) {
            run.getCTR().removeT(i);
        }
        run.setText(text);
    }

    private static boolean replace(List<TextSlot> slots, Pattern pattern, Function<MatchResult, String> replacer) {
        StringBuilder full = new StringBuilder();
        int[] starts = new int[slots.size()];
        for (int i = 0; i < slots.size(); i++) {
            starts[i] = full.length();
            full.append(slots.get(i).get());
        }
        Matcher matcher = pattern.matcher(full);
        List<MatchResult> matches = new ArrayList<>();
        while (matcher.find()) {
            matches.add(matcher.toMatchResult());
        }
        // Apply from the end so earlier offsets stay valid.
        for (int m = matches.size() - 1; m >= 0; m--) {
            MatchResult match = matches.get(m);
            if (match.end() > match.start()) {
                applyMatch(slots, starts, match.start(), match.end(), replacer.apply(match));
            }
        }
        return !matches.isEmpty();
    }

    private static void applyMatch(List<TextSlot> slots, int[] starts, int start, int end, String replacement) {
        int first = slotIndexAt(starts, slots, start);
        int last = slotIndexAt(starts, slots, end - 1);
        String prefix = slots.get(first).get().substring(0, start - starts[first]);
        String suffix = slots.get(last).get().substring(end - starts[last]);
        if (first == last) {
            slots.get(first).set(prefix + replacement + suffix);
            return;
        }
        slots.get(first).set(prefix + replacement);
        for (int i = first + 1; i < last; i++) {
            slots.get(i).set("");
        }
        slots.get(last).set(suffix);
    }

    private static int slotIndexAt(int[] starts, List<TextSlot> slots, int offset) {
        for (int i = slots.size() - 1; i >= 0; i--) {
            if (starts[i] <= offset && offset < starts[i] + slots.get(i).get().length()) {
                return i;
            }
        }
        throw new IllegalStateException("Offset outside paragraph text: " + offset);
    }

    private static TextSlot runSlot(XWPFRun run) {
        return new TextSlot() {
            @Override
            public String get() {
                return textOf(run);
            }

            @Override
            public void set(String text) {
                setRunText(run, text);
            }
        };
    }

    private static List<TextSlot> xmlSlots(XmlObject paragraph) {
        List<TextSlot> slots = new ArrayList<>();
        for (XmlObject textNode : paragraph.selectPath(NS + "$this//w:t")) {
            slots.add(new TextSlot() {
                @Override
                public String get() {
                    try (XmlCursor cursor = textNode.newCursor()) {
                        return cursor.getTextValue();
                    }
                }

                @Override
                public void set(String text) {
                    try (XmlCursor cursor = textNode.newCursor()) {
                        cursor.setTextValue(text);
                    }
                }
            });
        }
        return slots;
    }
}
