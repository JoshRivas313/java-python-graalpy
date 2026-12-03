# 03 – Python → Java interoperability

Python scripts that call Java. A tiny host (`ScriptRunner`) creates the GraalPy context and
exposes **only** the classes in its allow-list (`ArrayList`, `HashMap`, `Collections`, `Math`,
`StringBuilder`, `LocalDate`). No IO, process or native access is granted.

Requirements: JDK 21+. Run from this folder:

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.args=01_java_types.py"
.\mvnw.cmd -q compile exec:java "-Dexec.args=02_java_collections.py"
.\mvnw.cmd -q compile exec:java "-Dexec.args=03_java_methods.py"
```

Try adding `java.io.File` to `ALLOWED` to see the difference (then revert it).
