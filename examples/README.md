# Examples

`maven/` is an independent, runnable Maven project. It compiles tiny source
fixtures against test-only Spring annotation stubs so the example has no network
or application-framework prerequisite. Real applications use their normal Spring
dependency instead of these stubs.

Run every case from the repository root:

```sh
sh examples/maven/run-demo.sh --all
```

