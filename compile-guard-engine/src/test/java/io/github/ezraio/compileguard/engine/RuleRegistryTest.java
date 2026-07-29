package io.github.ezraio.compileguard.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleRegistryTest {
    @Test
    void brokenRulePackMetadataBecomesSortedStructuredCoreDiagnostics() {
        RuleRegistry registry = RuleRegistry.load(getClass().getClassLoader());

        assertTrue(registry.rules().isEmpty());
        assertEquals(2, registry.diagnostics().size());
        assertEquals("CG0002", registry.diagnostics().get(0).code);
        assertEquals("CG0002", registry.diagnostics().get(1).code);
        assertTrue(registry.diagnostics().get(0).message.contains("descriptor failed"));
        assertTrue(registry.diagnostics().get(1).message.contains("failed during initialization"));
        assertTrue(registry.diagnostics().get(0).message
                .compareTo(registry.diagnostics().get(1).message) < 0);
    }
}
