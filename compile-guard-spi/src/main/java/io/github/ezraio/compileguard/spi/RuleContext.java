package io.github.ezraio.compileguard.spi;

import java.util.List;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

/** Read-only JSR 269 services exposed to rule packs. */
public interface RuleContext {
    Elements getElements();

    Types getTypes();

    TypeElement findTypeElement(String qualifiedName);

    AnnotationMirror findAnnotation(Element element, String annotationQualifiedName);

    /** Includes the root itself and all enclosed source elements in stable order. */
    List<? extends Element> descendants(Element root);

    /** Stable key used by the host for ordering and optional rule-local ordering. */
    String elementKey(Element element);
}
