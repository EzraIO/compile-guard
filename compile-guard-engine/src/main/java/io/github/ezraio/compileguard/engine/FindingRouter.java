package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.RuleContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.Messager;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.tools.Diagnostic;

final class FindingRouter {
    private final Set<String> emittedKeys = new LinkedHashSet<String>();

    void report(
            Messager messager,
            ProcessorMode mode,
            RuleContext context,
            List<Finding> findings) {
        List<Finding> uniqueFindings = new ArrayList<Finding>();
        for (Finding finding : findings) {
            String key = keyFor(finding, context);
            if (emittedKeys.add(key)) {
                uniqueFindings.add(finding);
            }
        }
        Collections.sort(uniqueFindings, new Comparator<Finding>() {
            @Override
            public int compare(Finding left, Finding right) {
                int locationComparison = context.elementKey(left.getElement())
                        .compareTo(context.elementKey(right.getElement()));
                if (locationComparison != 0) {
                    return locationComparison;
                }
                int ruleComparison = left.getRule().getCode()
                        .compareTo(right.getRule().getCode());
                if (ruleComparison != 0) {
                    return ruleComparison;
                }
                int messageComparison = left.getMessage().compareTo(right.getMessage());
                if (messageComparison != 0) {
                    return messageComparison;
                }
                return keyFor(left, context).compareTo(keyFor(right, context));
            }
        });
        for (Finding finding : uniqueFindings) {
            reportFinding(messager, mode, finding);
        }
    }

    private String keyFor(Finding finding, RuleContext context) {
        AnnotationMirror annotation = finding.getAnnotation();
        AnnotationValue value = finding.getAnnotationValue();
        return finding.getRule().getCode() + "\u0000"
                + context.elementKey(finding.getElement()) + "\u0000"
                + (annotation == null ? "" : annotation.toString()) + "\u0000"
                + (value == null ? "" : value.toString()) + "\u0000"
                + finding.getMessage();
    }

    private void reportFinding(Messager messager, ProcessorMode mode, Finding finding) {
        Diagnostic.Kind kind = diagnosticKind(mode, finding);
        String message = "[" + finding.getRule().getCode() + "] " + finding.getMessage();
        Element element = finding.getElement();
        AnnotationMirror annotation = finding.getAnnotation();
        AnnotationValue value = finding.getAnnotationValue();
        if (element != null && annotation != null && value != null) {
            messager.printMessage(kind, message, element, annotation, value);
        }
        else if (element != null && annotation != null) {
            messager.printMessage(kind, message, element, annotation);
        }
        else if (element != null) {
            messager.printMessage(kind, message, element);
        }
        else {
            messager.printMessage(kind, message);
        }
    }

    private Diagnostic.Kind diagnosticKind(ProcessorMode mode, Finding finding) {
        if (finding.getSeverity() == DiagnosticSeverity.WARNING
                || mode == ProcessorMode.WARNING) {
            return Diagnostic.Kind.WARNING;
        }
        return Diagnostic.Kind.ERROR;
    }
}
