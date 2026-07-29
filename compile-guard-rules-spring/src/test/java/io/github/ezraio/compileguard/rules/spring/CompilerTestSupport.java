package io.github.ezraio.compileguard.rules.spring;

import io.github.ezraio.compileguard.processor.CompileGuardProcessor;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.processing.Processor;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

final class CompilerTestSupport {
    private CompilerTestSupport() {
    }

    static CompilationResult compile(Map<String, String> sources, String... processorOptions)
            throws IOException {
        return compileWithProcessors(
                sources,
                Collections.<Processor>singletonList(new CompileGuardProcessor()),
                processorOptions);
    }

    static CompilationResult compileWithProcessors(
            Map<String, String> sources,
            Iterable<? extends Processor> processors,
            String... processorOptions) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("A JDK compiler is required to run compiler integration tests.");
        }
        Path directory = Files.createTempDirectory("compile-guard-test-");
        StandardJavaFileManager fileManager = null;
        try {
            List<File> files = writeSources(directory, sources);
            Path classesDirectory = Files.createDirectories(directory.resolve("classes"));
            Path generatedSourcesDirectory =
                    Files.createDirectories(directory.resolve("generated-sources"));
            DiagnosticCollector<JavaFileObject> diagnostics =
                    new DiagnosticCollector<JavaFileObject>();
            fileManager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8);
            List<String> options = new ArrayList<String>();
            options.addAll(Arrays.asList(
                    "-proc:only",
                    "-source", "8",
                    "-target", "8",
                    "-d", classesDirectory.toString(),
                    "-s", generatedSourcesDirectory.toString(),
                    "-Xlint:-options",
                    "-classpath", System.getProperty("java.class.path")));
            options.addAll(Arrays.asList(processorOptions));
            JavaCompiler.CompilationTask task = compiler.getTask(
                    null,
                    fileManager,
                    diagnostics,
                    options,
                    null,
                    fileManager.getJavaFileObjectsFromFiles(files));
            task.setProcessors(processors);
            boolean success = task.call().booleanValue();
            return CompilationResult.freeze(success, diagnostics.getDiagnostics());
        }
        finally {
            if (fileManager != null) {
                fileManager.close();
            }
            deleteRecursively(directory);
        }
    }

    static Map<String, String> withSpringStubs(String className, String source) {
        Map<String, String> sources = new LinkedHashMap<String, String>();
        sources.put("org.springframework.transaction.annotation.Transactional",
                "package org.springframework.transaction.annotation;\n"
                        + "import java.lang.annotation.*;\n"
                        + "@Target({ElementType.TYPE, ElementType.METHOD})\n"
                        + "public @interface Transactional {\n"
                        + "  String value() default \"\";\n"
                        + "  String transactionManager() default \"\";\n"
                        + "  int timeout() default -1;\n"
                        + "  String timeoutString() default \"\";\n"
                        + "}\n");
        sources.put("org.springframework.scheduling.annotation.Async",
                "package org.springframework.scheduling.annotation;\n"
                        + "import java.lang.annotation.*;\n"
                        + "@Target({ElementType.TYPE, ElementType.METHOD})\n"
                        + "public @interface Async {}\n");
        sources.put("org.springframework.context.annotation.Configuration",
                "package org.springframework.context.annotation;\n"
                        + "import java.lang.annotation.*;\n"
                        + "@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})\n"
                        + "public @interface Configuration {}\n");
        sources.put(className, source);
        return sources;
    }

    private static List<File> writeSources(Path directory, Map<String, String> sources)
            throws IOException {
        List<File> files = new ArrayList<File>();
        for (Map.Entry<String, String> source : sources.entrySet()) {
            Path file = directory.resolve(source.getKey().replace('.', '/') + ".java");
            Files.createDirectories(file.getParent());
            Files.write(file, source.getValue().getBytes(StandardCharsets.UTF_8));
            files.add(file.toFile());
        }
        return files;
    }

    private static void deleteRecursively(Path directory) throws IOException {
        Files.walkFileTree(directory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
                    throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path path, IOException failure)
                    throws IOException {
                if (failure != null) {
                    throw failure;
                }
                Files.delete(path);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static final class CompilationResult {
        private final boolean success;
        private final List<RecordedDiagnostic> diagnostics;

        private CompilationResult(boolean success, List<RecordedDiagnostic> diagnostics) {
            this.success = success;
            this.diagnostics = diagnostics;
        }

        static CompilationResult freeze(
                boolean success,
                List<? extends Diagnostic<? extends JavaFileObject>> diagnostics) {
            List<RecordedDiagnostic> frozen = new ArrayList<RecordedDiagnostic>();
            for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics) {
                frozen.add(new RecordedDiagnostic(
                        diagnostic.getKind(),
                        diagnostic.getMessage(null),
                        diagnostic.getLineNumber()));
            }
            return new CompilationResult(success, Collections.unmodifiableList(frozen));
        }

        boolean isSuccess() {
            return success;
        }

        int countCode(String code) {
            int count = 0;
            for (RecordedDiagnostic diagnostic : diagnostics) {
                if (diagnostic.message.contains("[" + code + "]")) {
                    count++;
                }
            }
            return count;
        }

        RecordedDiagnostic firstCode(String code) {
            for (RecordedDiagnostic diagnostic : diagnostics) {
                if (diagnostic.message.contains("[" + code + "]")) {
                    return diagnostic;
                }
            }
            throw new AssertionError("Expected diagnostic " + code + " but found " + diagnostics + ".");
        }

        List<RecordedDiagnostic> diagnosticsForCode(String code) {
            List<RecordedDiagnostic> matches = new ArrayList<RecordedDiagnostic>();
            for (RecordedDiagnostic diagnostic : diagnostics) {
                if (diagnostic.message.contains("[" + code + "]")) {
                    matches.add(diagnostic);
                }
            }
            return Collections.unmodifiableList(matches);
        }

        List<RecordedDiagnostic> getDiagnostics() {
            return diagnostics;
        }
    }

    static final class RecordedDiagnostic {
        private final Diagnostic.Kind kind;
        private final String message;
        private final long line;

        private RecordedDiagnostic(Diagnostic.Kind kind, String message, long line) {
            this.kind = kind;
            this.message = message;
            this.line = line;
        }

        Diagnostic.Kind getKind() {
            return kind;
        }

        String getMessage() {
            return message;
        }

        long getLine() {
            return line;
        }

        @Override
        public String toString() {
            return kind + ":" + message + "@" + line;
        }
    }
}
