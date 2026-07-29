package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.lang.model.element.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleDispatcherTest {
    @Test
    void quarantinesFailedRulesWhileHealthyRulesContinueAcrossRounds() {
        CountingRule failed = new CountingRule("CGE1001", true);
        CountingRule healthy = new CountingRule("CGE1002", false);
        RuleDispatcher dispatcher = new RuleDispatcher();
        ProcessorOptions options = options();
        List<RegisteredRule> rules = Arrays.asList(
                registeredRule(failed),
                registeredRule(healthy));

        RuleDispatcher.Result first = dispatcher.dispatch(
                rules, options, new EmptyRoundContext(1), null, null);
        RuleDispatcher.Result second = dispatcher.dispatch(
                rules, options, new EmptyRoundContext(2), null, null);

        assertEquals(1, failed.invocations);
        assertEquals(2, healthy.invocations);
        assertEquals(1, first.failures().size());
        assertEquals("CG0004", first.failures().get(0).code);
        assertTrue(first.failures().get(0).message.contains("CGE1001"));
        assertTrue(second.failures().isEmpty());
        assertEquals(1, first.findings().size());
        assertEquals(1, second.findings().size());
        assertEquals("CGE1002", first.findings().get(0).getRule().getCode());
    }

    private static ProcessorOptions options() {
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();
        ProcessorOptions options = ProcessorOptions.parse(
                Collections.<String, String>emptyMap(), diagnostics);
        assertTrue(diagnostics.isEmpty());
        return options;
    }

    private static RegisteredRule registeredRule(CountingRule rule) {
        return new RegisteredRule("engine-test", rule, rule.descriptor());
    }

    private static final class CountingRule implements Rule {
        private final RuleDescriptor descriptor;
        private final boolean fail;
        private int invocations;

        private CountingRule(String code, boolean fail) {
            this.descriptor = new RuleDescriptor(code, code, DiagnosticSeverity.ERROR);
            this.fail = fail;
        }

        @Override
        public RuleDescriptor descriptor() {
            return descriptor;
        }

        @Override
        public void analyze(RoundContext round, RuleContext context, FindingSink findings) {
            invocations++;
            findings.report(Finding.of(descriptor, null, null, null, "Finding."));
            if (fail) {
                throw new IllegalStateException("simulated failure");
            }
        }
    }

    private static final class EmptyRoundContext implements RoundContext {
        private final int roundNumber;

        private EmptyRoundContext(int roundNumber) {
            this.roundNumber = roundNumber;
        }

        @Override
        public int getRoundNumber() {
            return roundNumber;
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
        public List<? extends Element> getRootElements() {
            return Collections.emptyList();
        }
    }
}
