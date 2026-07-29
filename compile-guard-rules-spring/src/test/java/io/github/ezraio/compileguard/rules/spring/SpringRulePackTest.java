package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.processor.CompileGuardProcessor;
import io.github.ezraio.compileguard.spi.RulePack;
import java.io.IOException;
import java.io.Writer;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringRulePackTest {
    @Test
    void discoversTheSpringPackThroughServiceLoader() {
        boolean found = false;
        for (RulePack pack : ServiceLoader.load(RulePack.class)) {
            if ("spring".equals(pack.descriptor().getId())) {
                found = true;
            }
        }
        assertTrue(found, "The Spring pack must be service-loadable on the processor path.");
    }

    @Test
    void reportsTransactionalAliasAndTimeoutConflictsAtAnnotationMembers() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.TransactionalConflicts",
                        "package sample;\n"
                                + "import org.springframework.transaction.annotation.Transactional;\n"
                                + "@Transactional(value = \"ordersTx\", transactionManager = \"billingTx\")\n"
                                + "class AliasConflict {}\n"
                                + "@Transactional(timeout = 30, timeoutString = \"${tx.timeout}\")\n"
                                + "class TimeoutConflict {}\n"));

        assertFalse(result.isSuccess());
        assertEquals(2, result.countCode("CGS1001"));
        assertEquals(Diagnostic.Kind.ERROR, result.firstCode("CGS1001").getKind());
        assertTrue(result.firstCode("CGS1001").getLine() > 0);
        assertTrue(result.firstCode("CGS1001").getMessage().contains("@Transactional attributes"));
    }

    @Test
    void reportsAsyncReturnAndConfigurationContracts() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.InvalidAsyncConfiguration",
                        "package sample;\n"
                                + "import org.springframework.context.annotation.Configuration;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "@Configuration\n"
                                + "class InvalidAsyncConfiguration {\n"
                                + "  @Async String warmUp() { return \"done\"; }\n"
                                + "}\n"));

        assertFalse(result.isSuccess());
        assertEquals(1, result.countCode("CGS2001"));
        assertEquals(1, result.countCode("CGS2002"));
        assertEquals(Diagnostic.Kind.ERROR, result.firstCode("CGS2001").getKind());
        assertEquals(Diagnostic.Kind.ERROR, result.firstCode("CGS2002").getKind());
        assertTrue(result.firstCode("CGS2001").getLine()
                != result.firstCode("CGS2002").getLine());
    }

    @Test
    void checksMethodsDeclaredInATypeLevelAsyncClassOnceAndInStableOrder() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.TypeLevelAsync",
                        "package sample;\n"
                                + "import java.util.concurrent.Future;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "@Async class TypeLevelAsync {\n"
                                + "  String zeta() { return \"z\"; }\n"
                                + "  String alpha() { return \"a\"; }\n"
                                + "  @Async String middle() { return \"m\"; }\n"
                                + "  void validVoid() {}\n"
                                + "  Future<String> validFuture() { return null; }\n"
                                + "}\n"));

        assertFalse(result.isSuccess());
        List<CompilerTestSupport.RecordedDiagnostic> diagnostics =
                result.diagnosticsForCode("CGS2001");
        assertEquals(3, diagnostics.size());
        assertEquals(6, diagnostics.get(0).getLine());
        assertEquals(7, diagnostics.get(1).getLine());
        assertEquals(5, diagnostics.get(2).getLine());
    }

    @Test
    void doesNotPropagateTypeLevelAsyncIntoNestedOrInheritedMethods() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.OuterAsync",
                        "package sample;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "class Parent { String inheritedNotInspected() { return \"parent\"; } }\n"
                                + "@Async class OuterAsync extends Parent {\n"
                                + "  String invalidOuter() { return \"outer\"; }\n"
                                + "  static class Nested {\n"
                                + "    String notAsync() { return \"nested\"; }\n"
                                + "  }\n"
                                + "}\n"));

        assertFalse(result.isSuccess());
        assertEquals(1, result.countCode("CGS2001"));
        assertEquals(5, result.firstCode("CGS2001").getLine());
    }

    @Test
    void checksSourcesGeneratedInALaterProcessingRound() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compileWithProcessors(
                CompilerTestSupport.withSpringStubs(
                        "sample.Trigger",
                        "package sample; class Trigger {}"),
                Arrays.asList(
                        new CompileGuardProcessor(),
                        new InvalidAsyncGeneratingProcessor()));

        assertFalse(result.isSuccess());
        assertEquals(1, result.countCode("CGS2001"));
        assertTrue(result.firstCode("CGS2001").getLine() > 0);
    }

    @Test
    void acceptsValidAsyncAndTransactionalShapes() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.ValidContracts",
                        "package sample;\n"
                                + "import java.util.concurrent.*;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "import org.springframework.transaction.annotation.Transactional;\n"
                                + "class ValidContracts {\n"
                                + "  @Async void fireAndForget() {}\n"
                                + "  @Async Future<String> future() { return null; }\n"
                                + "  @Async CompletableFuture<String> completable() { return null; }\n"
                                + "  @Transactional(value = \"ordersTx\", transactionManager = \"ordersTx\")\n"
                                + "  void aliasesAgree() {}\n"
                                + "  @Transactional(timeoutString = \"${tx.timeout}\") void timeoutStringOnly() {}\n"
                                + "}\n"));

        assertTrue(result.isSuccess(), result.getDiagnostics().toString());
        assertEquals(0, result.countCode("CGS1001"));
        assertEquals(0, result.countCode("CGS2001"));
        assertEquals(0, result.countCode("CGS2002"));
    }

    @Test
    void warningModeDowngradesOrdinaryRuleErrors() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.WarningMode",
                        "package sample;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "class WarningMode { @Async String invalid() { return \"x\"; } }\n"),
                "-Acompileguard.mode=warning");

        assertTrue(result.isSuccess(), result.getDiagnostics().toString());
        assertEquals(1, result.countCode("CGS2001"));
        assertEquals(Diagnostic.Kind.WARNING, result.firstCode("CGS2001").getKind());
    }

    @Test
    void disablesRulesByDiagnosticCode() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.DisabledRule",
                        "package sample;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "class DisabledRule { @Async String invalid() { return \"x\"; } }\n"),
                "-Acompileguard.disable=CGS2001");

        assertTrue(result.isSuccess(), result.getDiagnostics().toString());
        assertEquals(0, result.countCode("CGS2001"));
    }

    @Test
    void rejectsUnknownRuleSelectorsAsConfigurationErrors() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.UnknownSelector",
                        "package sample; class UnknownSelector {}"),
                "-Acompileguard.enable=does-not-exist");

        assertFalse(result.isSuccess());
        assertEquals(1, result.countCode("CG0001"));
        assertEquals(Diagnostic.Kind.ERROR, result.firstCode("CG0001").getKind());
    }

    @Test
    void recognizesComposedConfigurationAnnotations() throws Exception {
        CompilerTestSupport.CompilationResult result = CompilerTestSupport.compile(
                CompilerTestSupport.withSpringStubs(
                        "sample.ComposedConfiguration",
                        "package sample;\n"
                                + "import java.lang.annotation.*;\n"
                                + "import org.springframework.context.annotation.Configuration;\n"
                                + "import org.springframework.scheduling.annotation.Async;\n"
                                + "@Configuration @Target(ElementType.TYPE) @interface TeamConfiguration {}\n"
                                + "@TeamConfiguration class ComposedConfiguration {\n"
                                + "  @Async void warmUp() {}\n"
                                + "}\n"));

        assertFalse(result.isSuccess());
        assertEquals(1, result.countCode("CGS2002"));
        assertNotNull(result.firstCode("CGS2002"));
    }

    private static final class InvalidAsyncGeneratingProcessor extends AbstractProcessor {
        private boolean generated;

        @Override
        public Set<String> getSupportedAnnotationTypes() {
            return Collections.singleton("*");
        }

        @Override
        public SourceVersion getSupportedSourceVersion() {
            return SourceVersion.latestSupported();
        }

        @Override
        public boolean process(
                Set<? extends TypeElement> annotations,
                RoundEnvironment roundEnvironment) {
            if (generated || roundEnvironment.processingOver()) {
                return false;
            }
            generated = true;
            try {
                Writer writer = processingEnv.getFiler()
                        .createSourceFile("sample.GeneratedInvalidAsync")
                        .openWriter();
                try {
                    writer.write("package sample;\n"
                            + "import org.springframework.scheduling.annotation.Async;\n"
                            + "class GeneratedInvalidAsync {\n"
                            + "  @Async String generated() { return \"x\"; }\n"
                            + "}\n");
                }
                finally {
                    writer.close();
                }
            }
            catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
            return false;
        }
    }
}
