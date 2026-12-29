# Guía del taller

[Volver al README](../README.md)

Todo gira alrededor de lo mismo: ventas con producto, cantidad y precio. Cada carpeta funciona sola.

## 1. Fundamentos

Seis scripts de Python. Los ejecutas con Python normal y, si quieres, con GraalPy para comparar. [Abrir](../01-graalpy-fundamentals/)

## 2. Java llama a Python

```java
try (Context context = Context.create("python")) {
    context.eval("python", "def total(precio, cantidad): return precio * cantidad");
    Value total = context.getBindings("python").getMember("total");
    System.out.println(total.execute(2500, 2).asInt()); // 5000
}
```

Son cuatro ideas: crear un `Context`, evaluar código, pedir una función y leer su resultado como `Value`. **Ejercicio:** completa `FunctionExample`. [Abrir](../02-java-python-interop/)

## 3. Python llama a Java

```python
import java
ArrayList = java.type("java.util.ArrayList")
items = ArrayList()
items.add("Python")
```

Python solo puede usar las clases de una lista permitida. `java.io.File` no está en ella, así que falla. [Abrir](../03-python-java-interop/)

## 4. DataBridge

Una API real a la que le faltan cinco piezas:

| # | Archivo | Qué completar |
|---|---|---|
| 1 | `GraalPyExecutor.java` | Llamar a la función de Python |
| 2 | `CsvAnalysisService.java` | Convertir la respuesta de Python a Java |
| 3 | `CsvFileValidator.java` | Rechazar archivos binarios |
| 4 | `csv_processor.py` | Encontrar filas repetidas con pandas |
| 5 | `RuntimeService.java` | Comprobar que es el mismo proceso |

Empieza en [`starter`](../04-databridge-api/starter/) y compara con [`solution`](../04-databridge-api/solution/). Está terminado cuando pasan todas las pruebas.

## 5. Mediciones

Compara la API con otras tres formas de hacer lo mismo. [Resultados](MEDICIONES.md)

## Archivos de apoyo

- [`06-datasets`](../06-datasets/): ventas inventadas, desde 6 hasta unas 100.000 filas.
- [`07-postman`](../07-postman/): 13 peticiones listas para probar DataBridge.
