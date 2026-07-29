package io.github.ezraio.compileguard.processor;

import io.github.ezraio.compileguard.engine.CompileGuardOptions;
import java.util.ServiceLoader;
import javax.annotation.processing.Processor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessorRegistrationTest {
    @Test
    void processorIsDiscoverableThroughTheStandardServiceFile() {
        boolean found = false;
        for (Processor processor : ServiceLoader.load(Processor.class)) {
            if (processor instanceof CompileGuardProcessor) {
                found = true;
            }
        }
        assertTrue(found, "CompileGuardProcessor must be service-loadable.");
    }

    @Test
    void processorAdvertisesCoreOptionsAndAllAnnotations() {
        CompileGuardProcessor processor = new CompileGuardProcessor();

        assertTrue(processor.getSupportedAnnotationTypes().contains("*"));
        assertTrue(processor.getSupportedOptions().contains(CompileGuardOptions.MODE_OPTION));
        assertTrue(processor.getSupportedOptions().contains(CompileGuardOptions.ENABLE_OPTION));
        assertTrue(processor.getSupportedOptions().contains(CompileGuardOptions.DISABLE_OPTION));
    }
}
