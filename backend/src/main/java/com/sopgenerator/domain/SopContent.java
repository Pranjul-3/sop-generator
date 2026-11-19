package com.sopgenerator.domain;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The body sections of the SOP, in template order. The template's "Writing Style" section
 * is guidance only, so it is not part of the content.
 */
public record SopContent(
        List<String> purpose,
        Scope scope,
        List<Definition> definitions,
        List<Responsibility> responsibilities,
        List<String> healthSafety,
        List<String> equipment,
        List<String> training,
        List<String> access,
        List<String> timeframe,
        List<ProcedureSection> procedure,
        List<String> qualityControl,
        List<String> deviations,
        List<Metric> metrics,
        List<String> forms,
        List<Reference> references) {

    /** A→Z by term, ignoring case and accents; definitions without a term go last. */
    private static final Comparator<Definition> BY_TERM = Comparator
            .comparing((Definition d) -> d.term() == null || d.term().isBlank())
            .thenComparing(d -> d.term() == null ? "" : d.term().strip(), termCollator());

    private static Collator termCollator() {
        Collator collator = Collator.getInstance(Locale.ENGLISH);
        collator.setStrength(Collator.SECONDARY); // "api" and "API" sort together
        return collator;
    }

    /** The definitions A→Z by term (a new list; the original order is unchanged). */
    public static List<Definition> sortedByTerm(List<Definition> definitions) {
        return Lists.safe(definitions).stream().sorted(BY_TERM).toList();
    }

    /** The same content with the definitions A→Z. */
    public SopContent withDefinitionsSorted() {
        return new SopContent(purpose, scope, sortedByTerm(definitions), responsibilities, healthSafety, equipment,
                training, access, timeframe, procedure, qualityControl, deviations, metrics, forms, references);
    }

    public SopContent {
        purpose = Lists.safe(purpose);
        scope = scope == null ? new Scope(List.of(), List.of()) : scope;
        definitions = Lists.safe(definitions);
        responsibilities = Lists.safe(responsibilities);
        healthSafety = Lists.safe(healthSafety);
        equipment = Lists.safe(equipment);
        training = Lists.safe(training);
        access = Lists.safe(access);
        timeframe = Lists.safe(timeframe);
        procedure = Lists.safe(procedure);
        qualityControl = Lists.safe(qualityControl);
        deviations = Lists.safe(deviations);
        metrics = Lists.safe(metrics);
        forms = Lists.safe(forms);
        references = Lists.safe(references);
    }

    public record Scope(List<String> appliesTo, List<String> doesNotApplyTo) {
        public Scope {
            appliesTo = Lists.safe(appliesTo);
            doesNotApplyTo = Lists.safe(doesNotApplyTo);
        }
    }

    public record Definition(String term, String definition) {}

    public record Responsibility(String role, List<String> tasks) {
        public Responsibility {
            tasks = Lists.safe(tasks);
        }
    }

    public record ProcedureSection(String title, List<ProcedureStep> steps) {
        public ProcedureSection {
            steps = Lists.safe(steps);
        }
    }

    public record ProcedureStep(String text, List<String> substeps, String caution) {
        public ProcedureStep {
            substeps = Lists.safe(substeps);
        }
    }

    public record Metric(String kpi, String frequency) {}

    public record Reference(String title, String url) {}
}
