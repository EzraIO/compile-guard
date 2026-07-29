# Rule authoring guide

Create a `RulePack` implementation, register it under
`META-INF/services/io.github.ezraio.compileguard.spi.RulePack`, and return
rules with unique pack IDs and diagnostic codes.

```java
import io.github.ezraio.compileguard.spi.Rule;
import io.github.ezraio.compileguard.spi.RulePack;
import io.github.ezraio.compileguard.spi.RulePackDescriptor;
import java.util.Collection;
import java.util.Collections;

public final class ExampleRulePack implements RulePack {
    public RulePackDescriptor descriptor() {
        return new RulePackDescriptor("example", "Example rules");
    }

    public Collection<? extends Rule> rules() {
        return Collections.<Rule>singletonList(new ExampleRule());
    }
}
```

Compile the pack against `compile-guard-spi` only, and register the provider in
`src/main/resources/META-INF/services/io.github.ezraio.compileguard.spi.RulePack`.
The standard bundle may curate the pack later; do not make a pack depend on the
processor implementation.

Rules receive sorted roots and read-only `Elements`/`Types` services through
`RuleContext`. Report a `Finding` through `FindingSink`; do not retain javac
objects across rounds, call `Messager`, or write generated source. Use the
annotation mirror and member value as the finding anchor whenever available.
Each finding must use the rule's declared diagnostic code. The host canonicalizes
the descriptor metadata, rejects a mismatched code as a rule failure, and
discards all findings from a failed rule invocation.

Choose codes that remain stable across releases. A rule should explain a real
correctness or availability failure, have a small false-positive surface, and
include both valid and invalid compiler fixtures before it is enabled by the
standard bundle. Pack IDs and codes may not contain whitespace or commas, and
the selector `all` is reserved by the host.
