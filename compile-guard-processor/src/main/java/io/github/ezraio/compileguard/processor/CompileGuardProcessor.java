package io.github.ezraio.compileguard.processor;

import io.github.ezraio.compileguard.engine.CompileGuardEngine;
import io.github.ezraio.compileguard.engine.CompileGuardOptions;
import java.util.Collections;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedOptions;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;

/** Standard JSR 269 adapter for CompileGuard. */
@SupportedOptions({
        CompileGuardOptions.MODE_OPTION,
        CompileGuardOptions.ENABLE_OPTION,
        CompileGuardOptions.DISABLE_OPTION
})
public final class CompileGuardProcessor extends AbstractProcessor {
    private CompileGuardEngine engine;

    @Override
    public synchronized void init(ProcessingEnvironment environment) {
        super.init(environment);
        engine = new CompileGuardEngine(environment, getClass().getClassLoader());
    }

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
        return engine.process(annotations, roundEnvironment);
    }
}
