# Architecture

CompileGuard is a host for compile-time contracts, not a claim that one analysis
API can safely cover source declarations, method bodies, bytecode, and build
files. Version `0.1` implements one host: JSR 269.

```text
CompileGuardProcessor
        |
        v
ProcessorOptions -> RuleRegistry (ServiceLoader)
        |                                  |
        +---- ordered RoundContext --------+
                                           v
                              JSR 269 RulePack / Rule
                                           |
                                           v
                                  FindingSink (buffered)
                                           |
                                           v
                              FindingRouter -> javac Messager
```

## Ownership

- `compile-guard-spi` is the small, public rule-pack contract. It exposes
  read-only source/type services and a buffered finding sink.
- `compile-guard-engine` owns provider loading, option parsing, rule selection,
  stable ordering, deduplication, mode conversion, and diagnostic emission.
- `compile-guard-processor` is the only registered JSR 269 entry point.
- `compile-guard-rules-*` modules are independently distributable packs. A pack
  is loaded through `ServiceLoader<RulePack>` and cannot print diagnostics or
  generate files directly.
- `compile-guard-bundle-standard` is an intentionally thin distribution
  artifact. It brings the host and curated packs onto one processor path.

## Round contract

For every non-terminal annotation round, the engine:

1. snapshots and sorts source roots by a stable element key;
2. dispatches enabled packs and rules in pack-ID and rule-code order;
3. buffers rule findings;
4. deduplicates equivalent source anchors for the compilation;
5. sorts remaining findings deterministically; and
6. emits them using the most precise element, annotation, and annotation-value
   anchor supplied by the rule.

No `Element`, `TypeMirror`, `AnnotationMirror`, or `AnnotationValue` is allowed
to escape its annotation round. A rule with cross-round requirements must own
only stable string identities and must document how it rebuilds javac views.

## Diagnostic contract

Rules declare a stable code and default severity. A finding always uses that
descriptor severity; packs cannot override it ad hoc. A normal rule error becomes
a warning in `compileguard.mode=warning`; normal rule warnings remain warnings.
Invalid core options, duplicate pack/rule identifiers, provider load failures,
and recoverable rule implementation failures are always errors. JVM-level fatal
errors are intentionally not intercepted. The engine prefixes every message
with `[<code>]` and maintains deterministic output ordering.

Core diagnostics are reserved and are always errors:

| Code | Meaning |
| --- | --- |
| `CG0001` | Invalid CompileGuard option value or selector list |
| `CG0002` | Rule-pack discovery or initialization failure |
| `CG0003` | Duplicate pack ID or diagnostic code |
| `CG0004` | A rule threw while it was being evaluated |

## Explicit non-goals for v0.1

- Do not move the Swift/Thrift closure, generic identity, or metadata logic out
  of `thrift-annotation-lint`; those are domain-specific contracts.
- Do not expose a premature generic AST or bytecode SPI.
- Do not infer Spring proxy configuration, parse application configuration, or
  claim to detect self-invocation yet.
- Do not create a ServiceLoader extension point in the existing Thrift project.

When a real AST rule is ready, add a dedicated adapter module and preserve the
same buffered finding contract rather than leaking compiler-specific output
directly to packs.
