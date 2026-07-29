package io.github.ezraio.compileguard.engine;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ProcessorOptions {
    private final ProcessorMode mode;
    private final Set<String> enabled;
    private final Set<String> disabled;
    private final boolean valid;

    private ProcessorOptions(
            ProcessorMode mode,
            Set<String> enabled,
            Set<String> disabled,
            boolean valid) {
        this.mode = mode;
        this.enabled = enabled;
        this.disabled = disabled;
        this.valid = valid;
    }

    static ProcessorOptions parse(Map<String, String> rawOptions, List<CoreDiagnostic> diagnostics) {
        boolean valid = true;
        ProcessorMode mode = ProcessorMode.STRICT;
        String rawMode = rawOptions.get(CompileGuardOptions.MODE_OPTION);
        if (rawMode != null) {
            if ("strict".equals(rawMode)) {
                mode = ProcessorMode.STRICT;
            }
            else if ("warning".equals(rawMode)) {
                mode = ProcessorMode.WARNING;
            }
            else {
                diagnostics.add(new CoreDiagnostic(
                        "CG0001",
                        "Unsupported value '" + rawMode + "' for -A"
                                + CompileGuardOptions.MODE_OPTION
                                + ". Expected 'strict' or 'warning'.",
                        null));
                valid = false;
            }
        }

        Set<String> enabled = parseSelectors(
                CompileGuardOptions.ENABLE_OPTION, rawOptions, diagnostics);
        Set<String> disabled = parseSelectors(
                CompileGuardOptions.DISABLE_OPTION, rawOptions, diagnostics);
        if (enabled == null || disabled == null) {
            valid = false;
            enabled = Collections.emptySet();
            disabled = Collections.emptySet();
        }
        return new ProcessorOptions(mode, enabled, disabled, valid);
    }

    ProcessorMode mode() {
        return mode;
    }

    boolean isValid() {
        return valid;
    }

    boolean isRuleEnabled(String packId, String ruleCode) {
        boolean selected = enabled.isEmpty()
                || enabled.contains("all")
                || enabled.contains(packId)
                || enabled.contains(ruleCode);
        boolean disabledBySelector = disabled.contains("all")
                || disabled.contains(packId)
                || disabled.contains(ruleCode);
        return selected && !disabledBySelector;
    }

    void validateSelectors(RuleRegistry registry, List<CoreDiagnostic> diagnostics) {
        validateSelectors(CompileGuardOptions.ENABLE_OPTION, enabled, registry, diagnostics);
        validateSelectors(CompileGuardOptions.DISABLE_OPTION, disabled, registry, diagnostics);
    }

    private static Set<String> parseSelectors(
            String optionName,
            Map<String, String> rawOptions,
            List<CoreDiagnostic> diagnostics) {
        String rawValue = rawOptions.get(optionName);
        if (rawValue == null) {
            return Collections.emptySet();
        }
        String[] values = rawValue.split(",", -1);
        Set<String> selectors = new LinkedHashSet<String>();
        for (String value : values) {
            String selector = value.trim();
            if (selector.isEmpty()) {
                diagnostics.add(new CoreDiagnostic(
                        "CG0001",
                        "Option -A" + optionName
                                + " must contain comma-separated non-empty selectors.",
                        null));
                return null;
            }
            selectors.add(selector);
        }
        return Collections.unmodifiableSet(selectors);
    }

    private static void validateSelectors(
            String optionName,
            Set<String> selectors,
            RuleRegistry registry,
            List<CoreDiagnostic> diagnostics) {
        for (String selector : selectors) {
            if (!"all".equals(selector) && !registry.isKnownSelector(selector)) {
                diagnostics.add(new CoreDiagnostic(
                        "CG0001",
                        "Unknown selector '" + selector + "' in -A" + optionName
                                + ". Expected 'all', a loaded rule-pack ID, or a loaded rule code.",
                        null));
            }
        }
    }
}
