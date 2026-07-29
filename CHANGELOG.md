# Changelog

## 0.1.0-SNAPSHOT

- Created the Java 8 CompileGuard JSR 269 host and rule-pack SPI.
- Added the first Spring annotation-contract rule pack.
- Added deterministic diagnostics, strict/warning rollout mode, Maven bundle,
  compiler integration tests, and runnable Maven examples.
- Extended `CGS2001` to validate methods declared in a type-level `@Async` class.
- Cached source traversal within each processing round without retaining compiler
  elements across rounds.
- Quarantined failed rules after one `CG0004` diagnostic while continuing healthy
  rules in later rounds.
- Added multi-round, diagnostic routing, failure-isolation, and JaCoCo coverage
  verification.
