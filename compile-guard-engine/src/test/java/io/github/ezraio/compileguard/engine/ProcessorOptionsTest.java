package io.github.ezraio.compileguard.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessorOptionsTest {
    @Test
    void selectorsSupportPacksCodesAndDeterministicDisablePrecedence() {
        Map<String, String> raw = new HashMap<String, String>();
        raw.put(CompileGuardOptions.ENABLE_OPTION, "spring,CGX1001");
        raw.put(CompileGuardOptions.DISABLE_OPTION, "CGX1001");
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();

        ProcessorOptions options = ProcessorOptions.parse(raw, diagnostics);

        assertTrue(options.isValid());
        assertTrue(options.isRuleEnabled("spring", "CGS2001"));
        assertFalse(options.isRuleEnabled("other", "CGX1001"));
        assertFalse(options.isRuleEnabled("other", "CGX2001"));
        assertTrue(diagnostics.isEmpty());
    }

    @Test
    void invalidModeAndBlankSelectorsAreCoreConfigurationErrors() {
        Map<String, String> raw = new HashMap<String, String>();
        raw.put(CompileGuardOptions.MODE_OPTION, "verbose");
        raw.put(CompileGuardOptions.ENABLE_OPTION, "spring,");
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();

        ProcessorOptions options = ProcessorOptions.parse(raw, diagnostics);

        assertFalse(options.isValid());
        assertEquals(2, diagnostics.size());
        assertEquals("CG0001", diagnostics.get(0).code);
        assertEquals("CG0001", diagnostics.get(1).code);
    }

    @Test
    void warningModeIsAcceptedWithoutSelectors() {
        Map<String, String> raw = Collections.singletonMap(
                CompileGuardOptions.MODE_OPTION, "warning");
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();

        ProcessorOptions options = ProcessorOptions.parse(raw, diagnostics);

        assertTrue(options.isValid());
        assertEquals(ProcessorMode.WARNING, options.mode());
        assertTrue(options.isRuleEnabled("spring", "CGS2001"));
    }
}
