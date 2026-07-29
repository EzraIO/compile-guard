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
    }

    private static final class ElementKeyProbeProcessor extends AbstractProcessor {
        private static final List<String> PARAMETER_KEYS = new ArrayList<String>();

        static void reset() {
            PARAMETER_KEYS.clear();
        }

        static List<String> keys() {
            return new ArrayList<String>(PARAMETER_KEYS);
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
                for (Element element : context.descendants(root)) {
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
