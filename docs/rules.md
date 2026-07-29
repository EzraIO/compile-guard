# Rule reference

## Spring pack (`spring`)

The Spring pack recognizes public Spring annotation names without depending on
Spring at runtime. It validates only direct annotation use that javac resolves;
it does not scan XML, properties, or application contexts.

### `CGS1001`: conflicting `@Transactional` attributes

`value` and `transactionManager` are aliases. When both have non-empty,
different values, the declaration is rejected. When `timeoutString` exists and
contains text, it cannot be combined with a non-negative `timeout`.

The finding is anchored to the conflicting annotation member where possible.
The rule applies to direct `@Transactional` annotations on types and methods.

### `CGS2001`: unsupported `@Async` return type

Methods covered by a direct method-level `@Async` or by `@Async` on their
declaring type must return `void` or a subtype of
`java.util.concurrent.Future`. Type-level use covers methods declared directly
in that type; it is not propagated into nested types and does not inspect
inherited methods. Raw and parameterized `Future`, `CompletableFuture`, and
compatible Spring subtypes are accepted. Unresolved return types and type
variables are skipped conservatively to avoid cascaded compiler diagnostics.

### `CGS2002`: `@Async` in a configuration type

Spring documents that `@Async` is not supported within a `@Configuration`
class. The rule checks direct `@Async` use on a method or type within a direct
or meta-annotated configuration type. It recognizes direct and meta-annotated
configuration types, including common composed configuration annotations.
The finding is anchored to the relevant configuration annotation so it remains
visible alongside a separate `@Async` return-type diagnostic on JDK 8.

## Deliberate omissions

The initial Spring pack does not report `final`, `private`, or static AOP
methods, self invocation, rollback policy, or read-only writes. Those checks
need proxy-mode, AST, application-context, or organization-specific information
that a generic JSR 269 error rule cannot prove without unacceptable false
positives.
