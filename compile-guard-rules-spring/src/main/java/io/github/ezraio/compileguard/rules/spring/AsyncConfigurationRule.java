package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import java.util.HashSet;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;

final class AsyncConfigurationRule implements Rule {
    private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
            "CGS2002",
            "@Async inside a configuration type",
            DiagnosticSeverity.ERROR);

    @Override
    public RuleDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public void analyze(RoundContext round, RuleContext context, FindingSink findings) {
        for (Element root : round.getRootElements()) {
            for (Element element : context.descendants(root)) {
                AnnotationMirror async = context.findAnnotation(element, SpringAnnotationNames.ASYNC);
                if (async == null) {
                    continue;
                }
                TypeElement owner = enclosingType(element);
                AnnotationMirror configuration = owner == null
                        ? null
                        : configurationUse(owner);
                if (configuration != null) {
                    findings.report(Finding.of(
                            DESCRIPTOR,
                            owner,
                            configuration,
                            null,
                            "@Async is not supported within a @Configuration class."));
                }
            }
        }
    }

    private static TypeElement enclosingType(Element element) {
        Element current = element;
        while (current != null && !(current instanceof TypeElement)) {
            current = current.getEnclosingElement();
        }
        return current instanceof TypeElement ? (TypeElement) current : null;
    }

    /**
     * Returns the source-level configuration annotation applied to the owner.
     * This intentionally gives CGS2002 a different diagnostic position from
     * CGS2001, which is anchored to @Async on the method. JDK 8 javac can
     * otherwise collapse two processor errors emitted at the same location.
     */
    private static AnnotationMirror configurationUse(TypeElement type) {
        for (AnnotationMirror annotation : type.getAnnotationMirrors()) {
            TypeElement annotationType = annotationType(annotation);
            if (annotationType != null
                    && isConfigurationAnnotation(annotationType, new HashSet<String>())) {
                return annotation;
            }
        }
        return null;
    }

    private static boolean isConfigurationAnnotation(
            TypeElement annotationType,
            Set<String> visitedAnnotationTypes) {
        String name = annotationType.getQualifiedName().toString();
        if (SpringAnnotationNames.CONFIGURATION.equals(name)) {
            return true;
        }
        if (!visitedAnnotationTypes.add(name)) {
            return false;
        }
        for (AnnotationMirror annotation : annotationType.getAnnotationMirrors()) {
            TypeElement metaAnnotationType = annotationType(annotation);
            if (metaAnnotationType != null
                    && isConfigurationAnnotation(metaAnnotationType, visitedAnnotationTypes)) {
                return true;
            }
        }
        return false;
    }

    private static TypeElement annotationType(AnnotationMirror annotation) {
        Element annotationElement = annotation.getAnnotationType().asElement();
        return annotationElement instanceof TypeElement ? (TypeElement) annotationElement : null;
    }
}
