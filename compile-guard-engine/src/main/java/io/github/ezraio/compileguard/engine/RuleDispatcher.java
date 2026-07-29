package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.RuleContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.Element;

/** Dispatches enabled rules and quarantines a rule after its first failed round. */
final class RuleDispatcher {
    private final Set<String> failedRuleCodes = new LinkedHashSet<String>();

    Result dispatch(
            List<RegisteredRule> registeredRules,
            ProcessorOptions options,
            RoundContext round,
            RuleContext context,
            Element failureAnchor) {
        List<Finding> findings = new ArrayList<Finding>();
        List<CoreDiagnostic> failures = new ArrayList<CoreDiagnostic>();
        for (RegisteredRule registeredRule : registeredRules) {
            if (failedRuleCodes.contains(registeredRule.code)
                    || !options.isRuleEnabled(registeredRule.packId, registeredRule.code)) {
                continue;
            }
            RuleExecution.Result result = RuleExecution.run(registeredRule, round, context);
            if (result.isSuccessful()) {
                findings.addAll(result.findings());
            }
            else {
                failedRuleCodes.add(registeredRule.code);
                Throwable exception = result.failure();
                failures.add(new CoreDiagnostic(
                        "CG0004",
                        "Rule '" + registeredRule.code + "' failed: "
                                + exception.getClass().getSimpleName() + ".",
                        failureAnchor));
            }
        }
        return new Result(findings, failures);
    }

    static final class Result {
        private final List<Finding> findings;
        private final List<CoreDiagnostic> failures;

        private Result(List<Finding> findings, List<CoreDiagnostic> failures) {
            this.findings = Collections.unmodifiableList(new ArrayList<Finding>(findings));
            this.failures = Collections.unmodifiableList(new ArrayList<CoreDiagnostic>(failures));
        }

        List<Finding> findings() {
            return findings;
        }

        List<CoreDiagnostic> failures() {
            return failures;
        }
    }
}
