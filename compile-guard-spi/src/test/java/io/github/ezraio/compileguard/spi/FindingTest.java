package io.github.ezraio.compileguard.spi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FindingTest {
    @Test
    void findingSeverityAlwaysComesFromItsRuleDescriptor() {
        RuleDescriptor descriptor = new RuleDescriptor(
                "CGX1001", "Example warning", DiagnosticSeverity.WARNING);

        Finding finding = Finding.of(descriptor, null, null, null, "An example finding.");

        assertEquals(DiagnosticSeverity.WARNING, finding.getSeverity());
        assertEquals("CGX1001", finding.getRule().getCode());
    }

    @Test
    void descriptorsRejectBlankStableIdentifiers() {
        assertThrows(IllegalArgumentException.class,
                () -> new RuleDescriptor(" ", "Example", DiagnosticSeverity.ERROR));
        assertThrows(IllegalArgumentException.class,
                () -> new RulePackDescriptor(" ", "Example pack"));
    }

    @Test
    void descriptorsRejectIdentifiersAmbiguousToSelectorParsing() {
        assertThrows(IllegalArgumentException.class,
                () -> new RuleDescriptor("all", "Example", DiagnosticSeverity.ERROR));
        assertThrows(IllegalArgumentException.class,
                () -> new RuleDescriptor("CGX,1001", "Example", DiagnosticSeverity.ERROR));
        assertThrows(IllegalArgumentException.class,
                () -> new RulePackDescriptor("example pack", "Example pack"));
    }
}
