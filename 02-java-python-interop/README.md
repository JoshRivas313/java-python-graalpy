# 02 – Java ↔ Python interoperability (no Spring)

Standalone Maven project. Each class has a `main`; run one at a time.

Requirements: JDK 21+ (tested with Oracle JDK 22). Maven Wrapper included.

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=com.workshop.interop.HelloPython"
```

Replace `HelloPython` with: `EvalExample`, `CalculateTotalExample`, `FunctionExample` (plantilla), `FunctionExampleSolution`,
`TypesExample`, `ExceptionExample`, `ProcessIdExample`.

Tests: `.\mvnw.cmd test`

The examples write their Python code as text inside Java (`context.eval`), with no
external file. `src/main/resources/python/sales.py` is kept only for the tests.

Notes
- GraalPy 25.3.4.1 on a JDK other than 25 runs without the optimizing compiler
  (interpreter only). The warning is silenced in `.mvn/jvm.config` to reduce noise.
- Observed: evaluating a top-level `None` with `eval` yields the module, not a null value; call a function that returns `None` instead.
