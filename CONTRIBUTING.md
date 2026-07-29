# Contributing to CompileGuard

CompileGuard accepts focused rule packs and host improvements that have a clear
runtime failure model, a low false-positive rate, deterministic diagnostics,
and a runnable valid/invalid fixture pair.

Before opening a change:

1. Keep production code compatible with Java 8 and free of third-party runtime dependencies.
2. Keep diagnostics in English and assign a stable, documented code.
3. Do not call `Messager` or `Filer` from a rule pack; report through `FindingSink`.
4. Add tests for code, severity, message, source anchor, and warning-mode behavior.
5. Run `mvn --batch-mode --no-transfer-progress clean verify`.

Do not add an AST, bytecode, or build-system abstraction only because it might
be useful later. Introduce an adapter together with the first real rule that
needs it. By submitting a contribution, you agree to license it under Apache-2.0.

