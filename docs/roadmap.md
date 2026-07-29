# Roadmap and extension gates

CompileGuard grows by adding proven analysis surfaces, not by predeclaring a
universal abstraction. The initial JSR 269 host and Spring pack are intentionally
small enough to change safely.

## Next JSR 269 rule packs

Add a second pack only when it has a documented runtime failure, a low
false-positive contract, source-level fixtures, and an owner who will maintain
its compatibility matrix. Candidate families include persistence annotation
contracts and organization-specific API/dependency boundaries.

## javac Trees adapter

Proxy self-invocation, dangerous method calls, and control-flow patterns require
method-body syntax rather than only declarations and types. A `Trees` adapter
will be introduced together with the first such rule. It must remain optional,
degrade safely when compiler trees are unavailable, and submit findings through
the existing router.

## Bytecode architecture adapter

Package dependencies, cycles, and cross-module boundaries are better measured
from compiled bytecode. A future adapter may integrate or complement architecture
tests, but it must not pretend that bytecode findings are source-round findings.

## Build-policy adapter

Dependency alignment, plugin configuration, and publication policy belong at the
Maven/Gradle model layer. Add this only with a real policy pack and a build-tool
integration test suite.

## Thrift migration decision

`thrift-annotation-lint` remains a standalone product. Bringing it into
CompileGuard would require a dedicated compatibility migration that preserves
its diagnostic text, ordering, anchors, generic closure behavior, annotation
round semantics, and existing test suite. It is not a routine refactor.

