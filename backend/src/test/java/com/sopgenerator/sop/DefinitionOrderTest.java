package com.sopgenerator.sop;

import static org.assertj.core.api.Assertions.assertThat;

import com.sopgenerator.domain.SopContent;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefinitionOrderTest {

    @Test
    void definitionsSortAToZIgnoringCaseWithBlankTermsLast() {
        List<SopContent.Definition> sorted = SopContent.sortedByTerm(List.of(
                new SopContent.Definition("MFA", "Multifactor authentication"),
                new SopContent.Definition(" ", "No term"),
                new SopContent.Definition("azure", "Cloud"),
                new SopContent.Definition("API", "Interface"),
                new SopContent.Definition("Entra ID", "Identity")));
        assertThat(sorted).extracting(SopContent.Definition::term).containsExactly("API", "azure", "Entra ID", "MFA", " ");
    }
}
