package io.github.ezraio.compileguard.spi;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;

/** A buffered rule result anchored to the current annotation-processing round. */
public final class Finding {
    private final RuleDescriptor rule;
    private final Element element;
    private final AnnotationMirror annotation;
    private final AnnotationValue annotationValue;
    private final String message;

    private Finding(
            RuleDescriptor rule,
            Element element,
            AnnotationMirror annotation,
            AnnotationValue annotationValue,
            String message) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null.");
        }
        if (annotationValue != null && annotation == null) {
            throw new IllegalArgumentException(
                    "annotationValue requires a non-null annotation anchor.");
        }
        if (message == null || message.trim().isEmpty()) {
            throw new IllegalArgumentException("message must not be blank.");
        }
        this.rule = rule;
        this.element = element;
        this.annotation = annotation;
        this.annotationValue = annotationValue;
        this.message = message;
    }

    /**
     * Creates a normal rule finding. Its severity is always the rule
     * descriptor's declared default severity.
     */
    public static Finding of(
            RuleDescriptor rule,
            Element element,
            AnnotationMirror annotation,
            AnnotationValue annotationValue,
            String message) {
        return new Finding(
                rule,
                element,
                annotation,
                annotationValue,
                message);
    }

    public RuleDescriptor getRule() {
        return rule;
    }

    public DiagnosticSeverity getSeverity() {
        return rule.getDefaultSeverity();
    }

    public Element getElement() {
        return element;
    }

    public AnnotationMirror getAnnotation() {
        return annotation;
    }

    public AnnotationValue getAnnotationValue() {
        return annotationValue;
    }

    public String getMessage() {
        return message;
    }
}
