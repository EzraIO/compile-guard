package io.github.ezraio.compileguard.engine;

/** Distinguishes extension failures that can become diagnostics from JVM-fatal errors. */
final class FailureHandling {
    private FailureHandling() {
    }

    static boolean isFatal(Error error) {
        return error instanceof VirtualMachineError || error instanceof ThreadDeath;
    }
}
