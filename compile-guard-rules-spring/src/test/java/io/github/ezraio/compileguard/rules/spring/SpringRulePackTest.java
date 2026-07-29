package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.spi.RulePack;
import java.util.ServiceLoader;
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
}
