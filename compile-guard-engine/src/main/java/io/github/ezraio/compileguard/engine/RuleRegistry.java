package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import io.github.ezraio.compileguard.spi.RulePack;
import io.github.ezraio.compileguard.spi.RulePackDescriptor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.Set;

final class RuleRegistry {
    private final List<RegisteredRule> rules;
    private final List<CoreDiagnostic> diagnostics;
    private final Set<String> packIds;

    private RuleRegistry(
            List<RegisteredRule> rules,
            List<CoreDiagnostic> diagnostics,
            Set<String> packIds) {
        this.rules = rules;
        this.diagnostics = diagnostics;
        this.packIds = packIds;
    }

    static RuleRegistry load(ClassLoader classLoader) {
        List<RegisteredRule> loadedRules = new ArrayList<RegisteredRule>();
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();
        Set<String> packIds = new HashSet<String>();
        Set<String> ruleCodes = new HashSet<String>();
        ServiceLoader<RulePack> serviceLoader = ServiceLoader.load(RulePack.class, classLoader);
        Iterator<RulePack> iterator = serviceLoader.iterator();
        while (true) {
            RulePack pack;
            try {
                if (!iterator.hasNext()) {
                    break;
                }
                pack = iterator.next();
            }
            catch (ServiceConfigurationError error) {
                diagnostics.add(new CoreDiagnostic(
                        "CG0002",
                        "Failed to load a CompileGuard rule pack: " + safeMessage(error) + ".",
                        null));
                break;
            }
            catch (RuntimeException exception) {
                diagnostics.add(new CoreDiagnostic(
                        "CG0002",
                        "Failed to load a CompileGuard rule pack: "
                                + exception.getClass().getSimpleName() + ".",
                        null));
                break;
            }
            catch (Error error) {
                if (FailureHandling.isFatal(error)) {
                    throw error;
                }
                String message = error instanceof LinkageError
                        ? "Failed to link a CompileGuard rule pack: "
                                + error.getClass().getSimpleName() + "."
                        : "Failed to load a CompileGuard rule pack: "
                                + error.getClass().getSimpleName() + ".";
                diagnostics.add(new CoreDiagnostic("CG0002", message, null));
                break;
            }
            registerPack(pack, loadedRules, diagnostics, packIds, ruleCodes);
        }
        Collections.sort(loadedRules, new Comparator<RegisteredRule>() {
            @Override
            public int compare(RegisteredRule left, RegisteredRule right) {
                int packComparison = left.packId.compareTo(right.packId);
                if (packComparison != 0) {
                    return packComparison;
                }
                return left.code.compareTo(right.code);
            }
        });
        Collections.sort(diagnostics, new Comparator<CoreDiagnostic>() {
            @Override
            public int compare(CoreDiagnostic left, CoreDiagnostic right) {
                int codeComparison = left.code.compareTo(right.code);
                if (codeComparison != 0) {
                    return codeComparison;
                }
                return left.message.compareTo(right.message);
            }
        });
        return new RuleRegistry(
                Collections.unmodifiableList(loadedRules),
                Collections.unmodifiableList(diagnostics),
                Collections.unmodifiableSet(new HashSet<String>(packIds)));
    }

    List<RegisteredRule> rules() {
        return rules;
    }

    List<CoreDiagnostic> diagnostics() {
        return diagnostics;
    }

    boolean isKnownSelector(String selector) {
        if (packIds.contains(selector)) {
            return true;
        }
        for (RegisteredRule registeredRule : rules) {
            if (registeredRule.code.equals(selector)) {
                return true;
            }
        }
        return false;
    }

    private static void registerPack(
            RulePack pack,
            List<RegisteredRule> loadedRules,
            List<CoreDiagnostic> diagnostics,
            Set<String> packIds,
            Set<String> ruleCodes) {
        if (pack == null) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002", "A CompileGuard rule-pack provider returned null.", null));
            return;
        }
        String providerName = pack.getClass().getName();
        RulePackDescriptor descriptor;
        try {
            descriptor = pack.descriptor();
        }
        catch (RuntimeException exception) {
            diagnostics.add(packLoadFailure(providerName, exception));
            return;
        }
        catch (Error error) {
            if (FailureHandling.isFatal(error)) {
                throw error;
            }
            diagnostics.add(packLoadFailure(providerName, error));
            return;
        }
        if (descriptor == null) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack provider '" + providerName + "' returned no descriptor.",
                    null));
            return;
        }
        String packId = descriptor.getId();
        if (!packIds.add(packId)) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0003", "Duplicate CompileGuard rule-pack ID '" + packId + "'.", null));
            return;
        }
        Collection<? extends Rule> rules;
        try {
            rules = pack.rules();
        }
        catch (RuntimeException exception) {
            diagnostics.add(packLoadFailure(providerName, exception));
            return;
        }
        catch (Error error) {
            if (FailureHandling.isFatal(error)) {
                throw error;
            }
            diagnostics.add(packLoadFailure(providerName, error));
            return;
        }
        if (rules == null) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack '" + packId + "' returned no rule collection.",
                    null));
            return;
        }
        try {
            for (Rule rule : rules) {
                registerRule(packId, rule, loadedRules, diagnostics, ruleCodes);
            }
        }
        catch (RuntimeException exception) {
            diagnostics.add(packLoadFailure(providerName, exception));
        }
        catch (Error error) {
            if (FailureHandling.isFatal(error)) {
                throw error;
            }
            diagnostics.add(packLoadFailure(providerName, error));
        }
    }

    private static void registerRule(
            String packId,
            Rule rule,
            List<RegisteredRule> loadedRules,
            List<CoreDiagnostic> diagnostics,
            Set<String> ruleCodes) {
        if (rule == null) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack '" + packId + "' contains a null rule.",
                    null));
            return;
        }
        RuleDescriptor descriptor;
        try {
            descriptor = rule.descriptor();
        }
        catch (RuntimeException exception) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack '" + packId + "' contains a rule whose descriptor failed: "
                            + exception.getClass().getSimpleName() + ".",
                    null));
            return;
        }
        catch (Error error) {
            if (FailureHandling.isFatal(error)) {
                throw error;
            }
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack '" + packId + "' contains a rule whose descriptor failed: "
                            + error.getClass().getSimpleName() + ".",
                    null));
            return;
        }
        if (descriptor == null) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0002",
                    "Rule pack '" + packId + "' contains a rule without a descriptor.",
                    null));
            return;
        }
        String ruleCode = descriptor.getCode();
        if (!ruleCodes.add(ruleCode)) {
            diagnostics.add(new CoreDiagnostic(
                    "CG0003", "Duplicate CompileGuard rule code '" + ruleCode + "'.", null));
            return;
        }
        loadedRules.add(new RegisteredRule(packId, rule, descriptor));
    }

    private static CoreDiagnostic packLoadFailure(String providerName, Throwable exception) {
        return new CoreDiagnostic(
                "CG0002",
                "Rule pack provider '" + providerName + "' failed during initialization: "
                        + exception.getClass().getSimpleName() + ".",
                null);
    }

    private static String safeMessage(ServiceConfigurationError error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty()
                ? error.getClass().getSimpleName()
                : message;
    }
}
