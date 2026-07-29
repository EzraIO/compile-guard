# CompileGuard Maven demo

The demo intentionally uses a single annotation-processor path entry:

```xml
<artifactId>compile-guard-bundle-standard</artifactId>
```

The bundle resolves the processor and Spring rule pack transitively. `run-demo.sh`
first installs the local repository snapshot, then checks one valid case and
every documented invalid diagnostic.

```sh
sh run-demo.sh --all
sh run-demo.sh async-return-type
```

Each fixture includes minimal source-level Spring annotation stubs only to make
the demo independent of a Spring download. They are not part of CompileGuard or
a recommended application dependency.

