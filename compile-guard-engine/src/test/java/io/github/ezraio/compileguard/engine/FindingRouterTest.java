package io.github.ezraio.compileguard.engine;

import io.github.ezraio.compileguard.spi.DiagnosticSeverity;
import io.github.ezraio.compileguard.spi.Finding;
import io.github.ezraio.compileguard.spi.RuleContext;
import io.github.ezraio.compileguard.spi.RuleDescriptor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.processing.Messager;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FindingRouterTest {
    @Test
    void ordersFindingsDeterministicallyAndDeduplicatesAcrossReports() {
        FindingRouter router = new FindingRouter();
        RecordingMessager messager = new RecordingMessager();
        RuleContext context = new EmptyRuleContext();
        Finding second = finding("CGE2002", "Second.");
        Finding first = finding("CGE2001", "First.");

        router.report(messager, ProcessorMode.STRICT, context, Arrays.asList(second, first));
        router.report(messager, ProcessorMode.STRICT, context, Arrays.asList(first, second));

        assertEquals(2, messager.messages.size());
        assertEquals("[CGE2001] First.", messager.messages.get(0));
        assertEquals("[CGE2002] Second.", messager.messages.get(1));
        assertEquals(Arrays.asList(Diagnostic.Kind.ERROR, Diagnostic.Kind.ERROR), messager.kinds);
    }

    @Test
    void warningModeDowngradesRuleErrors() {
        RecordingMessager messager = new RecordingMessager();

        new FindingRouter().report(
                messager,
                ProcessorMode.WARNING,
                new EmptyRuleContext(),
                Arrays.asList(finding("CGE2001", "Warning.")));

        assertEquals(Arrays.asList(Diagnostic.Kind.WARNING), messager.kinds);
    }

    private static Finding finding(String code, String message) {
        return Finding.of(
                new RuleDescriptor(code, code, DiagnosticSeverity.ERROR),
                null,
                null,
                null,
                message);
    }

    private static final class EmptyRuleContext implements RuleContext {
        @Override
        public Elements getElements() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Types getTypes() {
            throw new UnsupportedOperationException();
        }

        @Override
        public TypeElement findTypeElement(String qualifiedName) {
            throw new UnsupportedOperationException();
        }

        @Override
        public AnnotationMirror findAnnotation(Element element, String annotationQualifiedName) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<? extends Element> descendants(Element root) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String elementKey(Element element) {
            return "";
        }
    }

    private static final class RecordingMessager implements Messager {
        private final List<Diagnostic.Kind> kinds = new ArrayList<Diagnostic.Kind>();
        private final List<String> messages = new ArrayList<String>();

        @Override
        public void printMessage(Diagnostic.Kind kind, CharSequence message) {
            kinds.add(kind);
            messages.add(message.toString());
        }

        @Override
        public void printMessage(Diagnostic.Kind kind, CharSequence message, Element element) {
            printMessage(kind, message);
        }

        @Override
        public void printMessage(
                Diagnostic.Kind kind,
                CharSequence message,
                Element element,
                AnnotationMirror annotation) {
            printMessage(kind, message);
        }

        @Override
        public void printMessage(
                Diagnostic.Kind kind,
                CharSequence message,
                Element element,
                AnnotationMirror annotation,
                AnnotationValue value) {
            printMessage(kind, message);
        }
    }
}
