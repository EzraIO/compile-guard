package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.RoundContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;

/**
 * Internal processor host shared by the public JSR 269 adapter. It is public
 * only because the processor is a separate Maven module; applications should
 * use {@code CompileGuardProcessor} instead.
 */
public final class CompileGuardEngine {
    private final ProcessingEnvironment environment;
    private final ProcessorOptions options;
    private final RuleRegistry registry;
    private final Jsr269RuleContext ruleContext;
    private final FindingRouter findingRouter = new FindingRouter();
    private final List<CoreDiagnostic> startupDiagnostics;
    private boolean startupDiagnosticsReported;
    private int roundNumber;

    public CompileGuardEngine(ProcessingEnvironment environment, ClassLoader packClassLoader) {
        this.environment = environment;
        this.ruleContext = new Jsr269RuleContext(environment);
        List<CoreDiagnostic> diagnostics = new ArrayList<CoreDiagnostic>();
        this.options = ProcessorOptions.parse(environment.getOptions(), diagnostics);
        this.registry = RuleRegistry.load(packClassLoader);
        diagnostics.addAll(registry.diagnostics());
        options.validateSelectors(registry, diagnostics);
        sortCoreDiagnostics(diagnostics);
        this.startupDiagnostics = Collections.unmodifiableList(diagnostics);
    }

    public boolean process(
            Set<? extends TypeElement> annotations,
            RoundEnvironment roundEnvironment) {
        roundNumber++;
        if (!startupDiagnosticsReported && !startupDiagnostics.isEmpty()) {
            reportCoreDiagnostics(startupDiagnostics);
            startupDiagnosticsReported = true;
        }
        if (!options.isValid() || !startupDiagnostics.isEmpty() || roundEnvironment.processingOver()) {
            return false;
        }

        List<Element> roots = new ArrayList<Element>(roundEnvironment.getRootElements());
        Collections.sort(roots, new Comparator<Element>() {
            @Override
            public int compare(Element left, Element right) {
                return ruleContext.elementKey(left).compareTo(ruleContext.elementKey(right));
            }
        });
        RoundContext round = new Jsr269RoundContext(
                roundNumber,
                roundEnvironment.processingOver(),
                roundEnvironment.errorRaised(),
                roots);
        List<Finding> findings = new ArrayList<Finding>();
        List<CoreDiagnostic> ruleFailures = new ArrayList<CoreDiagnostic>();
        for (RegisteredRule registeredRule : registry.rules()) {
            if (!options.isRuleEnabled(registeredRule.packId, registeredRule.code)) {
                continue;
            }
            RuleExecution.Result result = RuleExecution.run(registeredRule, round, ruleContext);
            if (result.isSuccessful()) {
                findings.addAll(result.findings());
            }
            else {
                Throwable exception = result.failure();
                ruleFailures.add(new CoreDiagnostic(
                        "CG0004",
                        "Rule '" + registeredRule.code + "' failed: "
                                + exception.getClass().getSimpleName() + ".",
                        roots.isEmpty() ? null : roots.get(0)));
            }
        }
        reportCoreDiagnostics(ruleFailures);
        findingRouter.report(environment.getMessager(), options.mode(), ruleContext, findings);
        return false;
    }

    private void reportCoreDiagnostics(List<CoreDiagnostic> diagnostics) {
        List<CoreDiagnostic> ordered = new ArrayList<CoreDiagnostic>(diagnostics);
        sortCoreDiagnostics(ordered);
        for (CoreDiagnostic diagnostic : ordered) {
            if (diagnostic.element == null) {
                environment.getMessager().printMessage(
                        Diagnostic.Kind.ERROR, diagnostic.formattedMessage());
            }
            else {
                environment.getMessager().printMessage(
                        Diagnostic.Kind.ERROR, diagnostic.formattedMessage(), diagnostic.element);
            }
        }
    }

    private static void sortCoreDiagnostics(List<CoreDiagnostic> diagnostics) {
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
    }
}
