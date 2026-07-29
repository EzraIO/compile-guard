package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import java.util.Collections;
import javax.lang.model.element.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleExecutionTest {
    private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
            "CGE1001", "Registered rule", DiagnosticSeverity.ERROR);

    @Test
    void discardsPartialFindingsWhenRuleFails() {
        RuleExecution.Result result = RuleExecution.run(
                registeredRule(new Rule() {
                    @Override
                    public RuleDescriptor descriptor() {
                        return DESCRIPTOR;
                    }

                    @Override
                    public void analyze(
                            RoundContext round,
                            RuleContext context,
                            FindingSink findings) {
                        findings.report(Finding.of(DESCRIPTOR, null, null, null, "Partial finding."));
                        throw new NoClassDefFoundError("missing optional dependency");
                    }
                }),
                new EmptyRoundContext(),
                null);

        assertFalse(result.isSuccessful());
        assertTrue(result.failure() instanceof NoClassDefFoundError);
        assertTrue(result.findings().isEmpty());
    }

    @Test
    void capturesNonFatalErrorsAsRuleFailures() {
        RuleExecution.Result result = RuleExecution.run(
                registeredRule(new Rule() {
                    @Override
                    public RuleDescriptor descriptor() {
                        return DESCRIPTOR;
                    }

                    @Override
                    public void analyze(
                            RoundContext round,
                            RuleContext context,
                            FindingSink findings) {
                        findings.report(Finding.of(DESCRIPTOR, null, null, null, "Partial finding."));
                        throw new AssertionError("broken rule assertion");
                    }
                }),
                new EmptyRoundContext(),
                null);

        assertFalse(result.isSuccessful());
        assertTrue(result.failure() instanceof AssertionError);
        assertTrue(result.findings().isEmpty());
    }

    @Test
    void letsVirtualMachineErrorsEscape() {
        assertThrows(OutOfMemoryError.class, () -> RuleExecution.run(
                registeredRule(new Rule() {
                    @Override
                    public RuleDescriptor descriptor() {
                        return DESCRIPTOR;
                    }

                    @Override
                    public void analyze(
                            RoundContext round,
                            RuleContext context,
                            FindingSink findings) {
                        throw new OutOfMemoryError("simulated virtual machine failure");
                    }
                }),
                new EmptyRoundContext(),
                null));
    }

    @Test
    void canonicalizesFindingMetadataToTheRegisteredDescriptor() {
        final RuleDescriptor alteredDescriptor = new RuleDescriptor(
                "CGE1001", "Altered title", DiagnosticSeverity.WARNING);
        RuleExecution.Result result = RuleExecution.run(
                registeredRule(new Rule() {
                    @Override
                    public RuleDescriptor descriptor() {
                        return DESCRIPTOR;
                    }

                    @Override
                    public void analyze(
                            RoundContext round,
                            RuleContext context,
                            FindingSink findings) {
                        findings.report(Finding.of(
                                alteredDescriptor, null, null, null, "Canonical finding."));
                    }
                }),
                new EmptyRoundContext(),
                null);

        assertTrue(result.isSuccessful());
        assertEquals(1, result.findings().size());
        assertSame(DESCRIPTOR, result.findings().get(0).getRule());
        assertEquals(DiagnosticSeverity.ERROR, result.findings().get(0).getSeverity());
    }

    @Test
    void rejectsFindingsForAnUnregisteredDiagnosticCode() {
        final RuleDescriptor otherDescriptor = new RuleDescriptor(
                "CGE2001", "Unexpected rule", DiagnosticSeverity.ERROR);
        RuleExecution.Result result = RuleExecution.run(
                registeredRule(new Rule() {
                    @Override
                    public RuleDescriptor descriptor() {
                        return DESCRIPTOR;
                    }

                    @Override
                    public void analyze(
                            RoundContext round,
                            RuleContext context,
                            FindingSink findings) {
                        findings.report(Finding.of(
                                otherDescriptor, null, null, null, "Unexpected finding."));
                    }
                }),
                new EmptyRoundContext(),
                null);

        assertFalse(result.isSuccessful());
        assertTrue(result.failure() instanceof IllegalArgumentException);
        assertTrue(result.findings().isEmpty());
    }

    private static RegisteredRule registeredRule(Rule rule) {
        return new RegisteredRule("engine-test", rule, DESCRIPTOR);
    }

    private static final class EmptyRoundContext implements RoundContext {
        @Override
        public int getRoundNumber() {
            return 1;
        }

        @Override
        public boolean isProcessingOver() {
            return false;
        }

        @Override
        public boolean isErrorRaised() {
            return false;
        }

        @Override
        public java.util.List<? extends Element> getRootElements() {
            return Collections.emptyList();
        }
    }
}
