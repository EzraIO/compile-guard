# CompileGuard

> Extensible compile-time contract checks for Java teams.

CompileGuard moves framework and team-contract failures from startup, integration
tests, or production into `javac` diagnostics. It starts with a small JSR 269
host and independently distributable rule packs. The host is intentionally not a
replacement for Error Prone, ArchUnit, or a build-policy tool: each analysis
surface needs its own adapter.

```text
Java source -> CompileGuard processor -> rule packs -> stable javac diagnostics
```

## Status

`0.1.0-SNAPSHOT` is a working foundation, not a promise of a finished universal
static-analysis framework. It contains one real rule pack for Spring annotation
contracts, a deterministic processor host, a one-path Maven bundle, integration
tests, and runnable examples. The existing `thrift-annotation-lint` project
remains independent; it is not copied into, or depended on by, this repository.

## What it checks today

The first pack, `compile-guard-rules-spring`, has no production dependency on
Spring. It recognizes Spring annotations by qualified name and currently emits
these stable English diagnostics:

| Code | Rule | Default severity |
| --- | --- | --- |
| `CGS1001` | Conflicting `@Transactional` alias or timeout attributes | Error |
| `CGS2001` | `@Async` method has an unsupported return type | Error |
| `CGS2002` | `@Async` method is declared in a `@Configuration` type | Error |

See [the rule reference](docs/rules.md) for scope and deliberate limitations.

## Maven

The standard bundle gives a team one CompileGuard annotation-processor path
entry. Maven resolves the processor and curated rule-pack dependencies
transitively. `annotationProcessorPaths` is exclusive in Maven, so retain a
separate `<path>` entry for Lombok, MapStruct, or every other processor your
build already uses.

Until an artifact is published, build the checkout once with
`mvn --batch-mode --no-transfer-progress install` so the snapshot is available
from the local Maven repository.

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <version>3.11.0</version>
            <configuration>
                <annotationProcessorPaths>
                    <path>
                        <groupId>io.github.ezraio.compileguard</groupId>
                        <artifactId>compile-guard-bundle-standard</artifactId>
                        <version>0.1.0-SNAPSHOT</version>
                    </path>
                </annotationProcessorPaths>
                <compilerArgs>
                    <arg>-Acompileguard.mode=strict</arg>
                </compilerArgs>
            </configuration>
        </plugin>
    </plugins>
</build>
```

When authoring a custom distribution, add `compile-guard-processor` and one or
more pack artifacts to the annotation-processor path. Packs are discovered by
the standard Java `ServiceLoader` mechanism. The standard bundle is a thin Maven
dependency bundle, not an uber JAR; direct `javac -processorpath` use must list
the processor and selected pack JARs explicitly.

## Options

| Option | Default | Meaning |
| --- | --- | --- |
| `compileguard.mode` | `strict` | `strict` reports rule errors as errors; `warning` downgrades rule errors to warnings. |
| `compileguard.enable` | all discovered rules | Comma-separated pack IDs or diagnostic codes to enable. |
| `compileguard.disable` | empty | Comma-separated pack IDs or diagnostic codes to disable. |

Core configuration and pack-loading failures are always errors. `warning` mode
is intended for gradual adoption; it never hides a configuration mistake. A
finding's descriptor owns its default severity, so a pack cannot quietly alter
the meaning of a stable diagnostic code per occurrence. Selectors must be
`all`, a loaded pack ID, or a loaded diagnostic code; unknown selectors are
configuration errors. Pack IDs and diagnostic codes cannot contain whitespace
or commas, and `all` is reserved.

## Architecture boundaries

The v0.1 host owns only JSR 269 lifecycle, pack discovery, deterministic
dispatch, options, finding routing, and diagnostics. A rule cannot call
`Messager` directly or generate source files. This keeps severity policy,
deduplication, ordering, and source anchoring consistent.

Future work may add adapters for javac Trees (call-site rules such as proxy
self-invocation), bytecode architecture rules, and build-file policy. Those
are deliberately not abstracted before a second real implementation needs
them. Read [the architecture](docs/architecture.md) and [extension roadmap](docs/roadmap.md)
before adding a pack.

## Build and demo

```sh
mvn --batch-mode --no-transfer-progress clean verify
sh examples/maven/run-demo.sh --all
```

The demo installs the local snapshot, validates one successful case, and then
confirms each invalid fixture fails with its expected diagnostic code.

## Compatibility

- Production bytecode: Java 8 (class-file major version 52)
- Supported compiler JDKs: 8, 11, 17, and 21
- Production dependencies: none beyond the JDK and JSR 269 APIs
- Diagnostics: stable codes, English messages, deterministic routing

The repository CI runs `mvn clean verify` on all four compiler JDKs and runs
the Maven bundle demo on JDK 8.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [the rule-authoring guide](docs/rule-authoring.md).
Contributions are licensed under Apache-2.0 unless explicitly agreed otherwise.
