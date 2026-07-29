package io.github.ezraio.compileguard.engine;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Jsr269RuleContextTest {
    @Test
    void parameterKeysIncludeTheOwningTypeAndDescendantsVisitParameters() {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertTrue(compiler != null, "A JDK compiler is required for this test.");
        ElementKeyProbeProcessor.reset();
        JavaCompiler.CompilationTask task = compiler.getTask(
                null,
                null,
                null,
                Arrays.<String>asList("-proc:only", "-source", "8", "-target", "8", "-Xlint:-options"),
                null,
                Arrays.<JavaFileObject>asList(
                        new SourceFile("sample.Marker",
                                "package sample; import java.lang.annotation.*; "
                                        + "@Target(ElementType.PARAMETER) public @interface Marker {}"),
                        new SourceFile("one.A",
                                "package one; import sample.Marker; public class A { "
                                        + "void same(@Marker String arg) {} }"),
                        new SourceFile("two.B",
                                "package two; import sample.Marker; public class B { "
                                        + "void same(@Marker String arg) {} }")));
        task.setProcessors(Collections.singletonList(new ElementKeyProbeProcessor()));

        assertTrue(task.call().booleanValue());
        List<String> keys = ElementKeyProbeProcessor.keys();
        assertEquals(2, keys.size());
        assertNotEquals(keys.get(0), keys.get(1));
        assertTrue(keys.get(0).contains("TYPE:one.A") || keys.get(1).contains("TYPE:one.A"));
        assertTrue(keys.get(0).contains("TYPE:two.B") || keys.get(1).contains("TYPE:two.B"));
        assertTrue(ElementKeyProbeProcessor.reusedWithinRound());
        assertFalse(ElementKeyProbeProcessor.reusedAcrossRounds());
    }

    private static final class ElementKeyProbeProcessor extends AbstractProcessor {
        private static final List<String> PARAMETER_KEYS = new ArrayList<String>();
        private static boolean reusedWithinRound;
        private static boolean reusedAcrossRounds;

        static void reset() {
            PARAMETER_KEYS.clear();
            reusedWithinRound = true;
            reusedAcrossRounds = false;
        }

        static List<String> keys() {
            return new ArrayList<String>(PARAMETER_KEYS);
        }

        static boolean reusedWithinRound() {
            return reusedWithinRound;
        }

        static boolean reusedAcrossRounds() {
            return reusedAcrossRounds;
        }

        @Override
        public java.util.Set<String> getSupportedAnnotationTypes() {
            return Collections.singleton("*");
        }

        @Override
        public SourceVersion getSupportedSourceVersion() {
            return SourceVersion.latestSupported();
        }

        @Override
        public boolean process(
                java.util.Set<? extends TypeElement> annotations,
                RoundEnvironment roundEnvironment) {
            if (roundEnvironment.processingOver()) {
                return false;
            }
            Jsr269RuleContext context = new Jsr269RuleContext(processingEnv);
            for (Element root : roundEnvironment.getRootElements()) {
                context.beginRound();
                List<? extends Element> first = context.descendants(root);
                List<? extends Element> second = context.descendants(root);
                reusedWithinRound &= first == second;
                context.endRound();
                context.beginRound();
                List<? extends Element> nextRound = context.descendants(root);
                reusedAcrossRounds |= first == nextRound;
                context.endRound();
                for (Element element : first) {
                    if (element.getKind() == ElementKind.PARAMETER) {
                        PARAMETER_KEYS.add(context.elementKey(element));
                    }
                }
            }
            return false;
        }
    }

    private static final class SourceFile extends SimpleJavaFileObject {
        private final String source;

        private SourceFile(String className, String source) {
            super(URI.create("string:///" + className.replace('.', '/') + Kind.SOURCE.extension),
                    Kind.SOURCE);
            this.source = source;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return source;
        }
    }
}
