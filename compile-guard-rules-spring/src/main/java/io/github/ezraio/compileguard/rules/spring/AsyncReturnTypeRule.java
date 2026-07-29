package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.FindingSink;
import io.github.ezraio.compileguard.spi.RoundContext;
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

final class AsyncReturnTypeRule implements Rule {
    private static final RuleDescriptor DESCRIPTOR = new RuleDescriptor(
            "CGS2001",
            "Unsupported @Async return type",
            DiagnosticSeverity.ERROR);

    @Override
    public RuleDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public void analyze(RoundContext round, RuleContext context, FindingSink findings) {
        TypeElement futureType = context.findTypeElement("java.util.concurrent.Future");
        if (futureType == null) {
            return;
        }
        for (Element root : round.getRootElements()) {
            for (Element element : context.descendants(root)) {
                if (element.getKind() != ElementKind.METHOD) {
                    continue;
                }
                AnnotationMirror annotation = context.findAnnotation(
                        element, SpringAnnotationNames.ASYNC);
                boolean typeLevel = false;
                if (annotation == null && element.getEnclosingElement() instanceof TypeElement) {
                    annotation = context.findAnnotation(
                            element.getEnclosingElement(), SpringAnnotationNames.ASYNC);
                    typeLevel = annotation != null;
                }
                if (annotation == null) {
                    continue;
                }
                TypeMirror returnType = ((ExecutableElement) element).getReturnType();
                if (isAccepted(returnType, futureType, context)) {
                    continue;
                }
                findings.report(Finding.of(
                        DESCRIPTOR,
                        element,
                        typeLevel ? null : annotation,
                        null,
                        "@Async methods must return void or a subtype of "
                                + "java.util.concurrent.Future."));
            }
        }
    }

    private boolean isAccepted(TypeMirror returnType, TypeElement futureType, RuleContext context) {
        TypeKind kind = returnType.getKind();
        if (kind == TypeKind.VOID || kind == TypeKind.ERROR || kind == TypeKind.TYPEVAR) {
            return true;
        }
        return context.getTypes().isAssignable(
                context.getTypes().erasure(returnType),
                context.getTypes().erasure(futureType.asType()));
    }
}
