# 2. Java llama a Python

[Volver al README](../README.md)

Ejemplos cortos en Java, sin Spring. Necesitas Java 21 o superior.

```powershell
.\mvnw.cmd -q compile exec:java "-Dexec.mainClass=com.workshop.interop.HelloPython"
```

Cambia `HelloPython` por el que quieras probar:

| Clase | Qué muestra |
|---|---|
| `HelloPython` | Crear un `Context` y ejecutar Python |
| `EvalExample` | Evaluar una expresión |
| `CalculateTotalExample` | Llamar a una función |
| `FunctionExample` | **Ejercicio** para completar |
| `FunctionExampleSolution` | Su solución |
| `TypesExample` | Pasar números, listas y diccionarios |
| `ExceptionExample` | Atrapar un error de Python |
| `ProcessIdExample` | Java y Python son el mismo proceso |

Pruebas: `.\mvnw.cmd test`

**Un detalle curioso:** evaluar `None` suelto con `eval` no devuelve un valor nulo, sino el módulo. Para recibir un nulo, llama a una función que devuelva `None`.
