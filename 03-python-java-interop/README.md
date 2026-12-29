# 3. Python llama a Java

[Volver al README](../README.md)

Tres scripts de Python que usan clases de Java. Necesitas Java 21 o superior.

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.args=01_java_types.py"
.\mvnw.cmd -q compile exec:java "-Dexec.args=02_java_collections.py"
.\mvnw.cmd -q compile exec:java "-Dexec.args=03_java_methods.py"
```

`ScriptRunner` solo deja usar las clases de su lista `ALLOWED`: `ArrayList`, `HashMap`, `Collections`, `Math`, `StringBuilder` y `LocalDate`. No da acceso a archivos ni a otros programas.

**Pruébalo:** añade `java.io.File` a la lista, repite el primer script y mira qué cambia. Después quítalo.
