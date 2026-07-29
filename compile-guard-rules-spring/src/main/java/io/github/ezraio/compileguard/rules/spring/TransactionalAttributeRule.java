package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import java.util.Map;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;

final class TransactionalAttributeRule implements Rule {
    private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
            "CGS1001",
            "Conflicting @Transactional attributes",
            DiagnosticSeverity.ERROR);

    @Override
    public RuleDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public void analyze(RoundContext round, RuleContext context, FindingSink findings) {
        for (Element root : round.getRootElements()) {
            for (Element element : context.descendants(root)) {
                AnnotationMirror annotation = context.findAnnotation(
                        element, SpringAnnotationNames.TRANSACTIONAL);
                if (annotation != null) {
                    validate(element, annotation, context, findings);
                }
            }
        }
    }

    private void validate(
            Element element,
            AnnotationMirror annotation,
            RuleContext context,
            FindingSink findings) {
        Map<? extends ExecutableElement, ? extends AnnotationValue> values =
                context.getElements().getElementValuesWithDefaults(annotation);
        AnnotationValue value = annotationValue(values, "value");
        AnnotationValue transactionManager = annotationValue(values, "transactionManager");
        String valueText = stringValue(value);
        String managerText = stringValue(transactionManager);
        if (!valueText.isEmpty() && !managerText.isEmpty() && !valueText.equals(managerText)) {
            findings.report(Finding.of(
                    DESCRIPTOR,
                    element,
                    annotation,
                    transactionManager,
                    "@Transactional attributes 'value' and 'transactionManager' are aliases and "
                            + "must not specify different values."));
        }

        AnnotationValue timeout = annotationValue(values, "timeout");
        AnnotationValue timeoutString = annotationValue(values, "timeoutString");
        if (timeoutString != null && hasText(stringValue(timeoutString))
                && integerValue(timeout) >= 0) {
            findings.report(Finding.of(
                    DESCRIPTOR,
                    element,
                    annotation,
                    timeoutString,
                    "@Transactional attributes 'timeout' and 'timeoutString' cannot be "
                            + "specified together."));
        }
    }

    private static AnnotationValue annotationValue(
            Map<? extends ExecutableElement, ? extends AnnotationValue> values,
            String name) {
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry
                : values.entrySet()) {
            if (name.equals(entry.getKey().getSimpleName().toString())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String stringValue(AnnotationValue value) {
        return value != null && value.getValue() instanceof String
                ? (String) value.getValue()
                : "";
    }

    private static int integerValue(AnnotationValue value) {
        return value != null && value.getValue() instanceof Integer
                ? ((Integer) value.getValue()).intValue()
                : -1;
    }

    private static boolean hasText(String value) {
        return value.trim().length() > 0;
    }
}
