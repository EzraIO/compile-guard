package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.RuleContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.Parameterizable;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

final class Jsr269RuleContext implements RuleContext {
    private final Elements elements;
    private final Types types;
    private final Map<Element, List<? extends Element>> roundDescendants =
            new IdentityHashMap<Element, List<? extends Element>>();
    private boolean roundActive;

    Jsr269RuleContext(ProcessingEnvironment environment) {
        this.elements = environment.getElementUtils();
        this.types = environment.getTypeUtils();
    }

    @Override
    public Elements getElements() {
        return elements;
    }

    @Override
    public Types getTypes() {
        return types;
    }

    @Override
    public TypeElement findTypeElement(String qualifiedName) {
        return elements.getTypeElement(qualifiedName);
    }

    @Override
    public AnnotationMirror findAnnotation(Element element, String annotationQualifiedName) {
        if (element == null) {
            return null;
        }
        for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
            Element annotationElement = annotation.getAnnotationType().asElement();
            if (annotationElement instanceof TypeElement
                    && annotationQualifiedName.equals(
                    ((TypeElement) annotationElement).getQualifiedName().toString())) {
                return annotation;
            }
        }
        return null;
    }

    @Override
    public List<? extends Element> descendants(Element root) {
        if (roundActive) {
            List<? extends Element> cached = roundDescendants.get(root);
            if (cached != null) {
                return cached;
            }
        }
        List<Element> result = new ArrayList<Element>();
        collect(root, result);
        List<? extends Element> descendants = Collections.unmodifiableList(result);
        if (roundActive) {
            roundDescendants.put(root, descendants);
        }
        return descendants;
    }

    void beginRound() {
        roundDescendants.clear();
        roundActive = true;
    }

    void endRound() {
        roundActive = false;
        roundDescendants.clear();
    }

    @Override
    public String elementKey(Element element) {
        if (element == null) {
            return "";
        }
        Element enclosing = element.getEnclosingElement();
        String prefix = enclosing == null ? "" : elementKey(enclosing) + '\u0000';
        return prefix + componentKey(element);
    }

    private void collect(Element element, List<Element> result) {
        result.add(element);
        List<Element> enclosed = new ArrayList<Element>(element.getEnclosedElements());
        if (element instanceof Parameterizable) {
            enclosed.addAll(((Parameterizable) element).getTypeParameters());
        }
        if (element instanceof ExecutableElement) {
            enclosed.addAll(((ExecutableElement) element).getParameters());
        }
        Collections.sort(enclosed, new Comparator<Element>() {
            @Override
            public int compare(Element left, Element right) {
                return elementKey(left).compareTo(elementKey(right));
            }
        });
        for (Element child : enclosed) {
            collect(child, result);
        }
    }

    private String componentKey(Element element) {
        if (element instanceof PackageElement) {
            return "PACKAGE:" + ((PackageElement) element).getQualifiedName();
        }
        if (element instanceof TypeElement) {
            return "TYPE:" + ((TypeElement) element).getQualifiedName();
        }
        return element.getKind().name() + ':' + element.getSimpleName() + ':' + element.asType();
    }
}
