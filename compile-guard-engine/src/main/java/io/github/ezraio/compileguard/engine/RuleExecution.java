package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.RuleContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Executes one registered rule without allowing failed executions to leak findings. */
final class RuleExecution {
    private RuleExecution() {
    }

    static Result run(RegisteredRule registeredRule, RoundContext round, RuleContext context) {
        List<Finding> findings = new ArrayList<Finding>();
        try {
            registeredRule.rule.analyze(
                    round, context, new BoundFindingSink(registeredRule, findings));
            return Result.success(findings);
        }
        catch (RuntimeException exception) {
            return Result.failure(exception);
        }
        catch (Error error) {
            if (FailureHandling.isFatal(error)) {
                throw error;
            }
            return Result.failure(error);
        }
    }

    static final class Result {
        private final List<Finding> findings;
        private final Throwable failure;

        private Result(List<Finding> findings, Throwable failure) {
            this.findings = findings;
            this.failure = failure;
        }

        static Result success(List<Finding> findings) {
            return new Result(
                    Collections.unmodifiableList(new ArrayList<Finding>(findings)), null);
        }

        static Result failure(Throwable failure) {
            return new Result(Collections.<Finding>emptyList(), failure);
        }

        boolean isSuccessful() {
            return failure == null;
        }

        List<Finding> findings() {
            return findings;
        }

        Throwable failure() {
            return failure;
        }
    }

    private static final class BoundFindingSink implements FindingSink {
        private final RegisteredRule registeredRule;
        private final List<Finding> findings;

        private BoundFindingSink(RegisteredRule registeredRule, List<Finding> findings) {
            this.registeredRule = registeredRule;
            this.findings = findings;
        }

        @Override
        public void report(Finding finding) {
            if (finding == null) {
                throw new IllegalArgumentException("A CompileGuard rule reported a null finding.");
            }
            String reportedCode = finding.getRule().getCode();
            if (!registeredRule.code.equals(reportedCode)) {
                throw new IllegalArgumentException(
                        "Rule '" + registeredRule.code + "' reported a finding for diagnostic code '"
                                + reportedCode + "'.");
            }
            findings.add(Finding.of(
                    registeredRule.descriptor,
                    finding.getElement(),
                    finding.getAnnotation(),
                    finding.getAnnotationValue(),
                    finding.getMessage()));
        }
    }
}
