# Python dentro de Java

### ¿Y si tu aplicación Java pudiera usar pandas sin levantar otro servidor?

![Java 22+](https://img.shields.io/badge/Java-22%2B-orange) ![Python 3.13](https://img.shields.io/badge/Python-3.13-blue) ![GraalPy 25.3](https://img.shields.io/badge/GraalPy-25.3-red) ![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-green) ![pandas 3.0](https://img.shields.io/badge/pandas-3.0-purple) ![Licencia MIT](https://img.shields.io/badge/Licencia-MIT-lightgrey)

Taller de PyDay 2026 sobre **GraalPy**, que permite ejecutar Python dentro de un programa Java. Empieza con un «hola» y termina con **DataBridge**, una API que limpia y analiza ventas con pandas.

[Un ejemplo](#un-ejemplo) · [Pruébalo](#pruébalo) · [El taller](#el-taller) · [Para desarrolladores](#para-desarrolladores)

## Un ejemplo

Le envías este archivo de ventas, con errores a propósito:

| product | quantity | price | |
|---|---|---|---|
| Laptop | 2 | 2500 | |
| Mouse | 5 | 50 | |
| Mouse | 5 | 50 | repetida |
| Teclado | | 120 | sin cantidad |
| Monitor | abc | 800 | cantidad inválida |
| USB | 3 | 25 | |

Java lo recibe, Python lo analiza y Java responde:

![Respuesta de la API: 6 filas, 3 válidas, 1 repetida, 2 inválidas y 5325 en ventas](docs/capturas/respuesta.png)

Todo ocurre **en el mismo programa**. Java y Python tienen incluso el mismo número de proceso.

## Pruébalo

La prueba más corta solo necesita Java 21 o superior:

```bash
cd 02-java-python-interop
./mvnw -q compile exec:java "-Dexec.mainClass=com.workshop.interop.ProcessIdExample"
```

```text
Java   PID = 24773
Python PID = 24773
same process? true
```

En Windows usa `.\mvnw.cmd` en lugar de `./mvnw`. Para levantar la API completa necesitas Java 22 o superior: sigue la [instalación](docs/INSTALACION.md).

## El taller

| Paso | Qué aprendes |
|---|---|
| [1. Fundamentos](01-graalpy-fundamentals/) | El mismo código en Python normal y en GraalPy |
| [2. Java llama a Python](02-java-python-interop/) | Ejecutar funciones de Python y leer su resultado |
| [3. Python llama a Java](03-python-java-interop/) | Usar clases de Java desde Python, solo las permitidas |
| [4. DataBridge](04-databridge-api/) | Una API con pandas, con 5 ejercicios y su solución |
| [5. Mediciones](05-benchmarks/) | Cuánto cuesta frente a otras opciones |

> **In English:** a hands-on workshop on running Python and pandas inside a Java application with GraalPy. It goes from a first script to a Spring Boot API that cleans and analyses sales CSVs in a single process, with exercises, solutions and honest benchmarks.

---

# Para desarrolladores

[Cómo funciona](#cómo-funciona) · [Tecnologías](#tecnologías) · [Decisiones](#decisiones) · [Resultados](#resultados) · [API](#api) · [Documentación](#documentación) · [Límites](#límites)

## Cómo funciona

```mermaid
flowchart LR
    C[Cliente] -->|CSV| A[API de Spring Boot]
    A --> V{Revisión en Java}
    V -->|no es válido| E[Error claro]
    V -->|válido| Q[Cola]
    Q --> P
    subgraph Mismo proceso
        A
        V
        Q
        P[Un hilo con GraalPy y pandas]
    end
    P -->|resumen o CSV limpio| C
```

## Tecnologías

| Pieza | Tecnología | Para qué |
|---|---|---|
| API | Spring Boot 3.5 | Recibir el archivo y responder |
| Python dentro de Java | GraalPy 25.3 | Ejecutar los módulos `.py` |
| Análisis | pandas 3.0 | Limpiar y calcular |
| Documentación | springdoc (Swagger) | Probar la API |
| Comparación | FastAPI | La alternativa habitual: dos servicios |

## Decisiones

- **Un solo hilo usa Python.** pandas trae código nativo y solo un contexto de GraalPy por programa puede cargarlo. [`GraalPyExecutor`](04-databridge-api/solution/src/main/java/com/databridge/runtime/GraalPyExecutor.java) es la única clase que lo toca.
- **La cola tiene límite.** Si se llena, responde `503` y dice cuándo reintentar, en lugar de acumular peticiones.
- **El CSV es un dato, nunca código.** Llega a Python como argumento de una función.
- **Java revisa primero.** Tamaño, tipo y codificación se comprueban antes de gastar tiempo en Python.
- **Las reglas están en un solo archivo:** [`csv_processor.py`](04-databridge-api/solution/src/main/resources/python/csv_processor.py).

## Resultados

El mismo análisis, medido de dos formas en una laptop con Windows (tiempo mediano por petición):

| Filas | Java + GraalPy, un programa | Java + FastAPI, dos programas |
|---|---|---|
| 1.000 | 362 ms | **35 ms** |
| 10.000 | 1,0 s | **0,08 s** |
| 100.000 | 7,8 s | **0,5 s** |

**GraalPy fue unas 10 a 15 veces más lento** y usó más memoria. A cambio, hay un solo programa que instalar, desplegar y vigilar. Tiene sentido para tareas pequeñas o para aprovechar código Python que ya existe; con mucho tráfico conviene separar los servicios. [Mediciones completas](docs/MEDICIONES.md).

## API

| Método y ruta | Qué hace |
|---|---|
| `POST /api/v1/csv-analyses` | Analiza un CSV de ventas |
| `POST /api/v1/csv-cleanups` | Devuelve el CSV limpio |
| `GET /api/v1/runtime` | Muestra qué Python está corriendo |

![Las tres rutas de DataBridge en Swagger](docs/capturas/api.png)

## Documentación

| Si quieres saber… | Abre |
|---|---|
| Cómo instalarlo y qué hacer si falla | [Instalación](docs/INSTALACION.md) |
| Cómo hacer el taller paso a paso | [Guía del taller](docs/TALLER.md) |
| Cómo está organizado el código | [Arquitectura](docs/ARQUITECTURA.md) |
| Qué pasa con cada petición | [Flujos](docs/FLUJOS.md) |
| Las rutas y los errores | [API](docs/API.md) |
| La URL, la entrada y la salida de cada ruta | [Modelado de la API](docs/MODELADO_API.md) |
| Cuánto tarda y cuánta memoria usa | [Mediciones](docs/MEDICIONES.md) |

## Límites

- Es material educativo: no tiene usuarios ni contraseña y solo escucha en tu equipo.
- pandas en GraalPy todavía es experimental y tarda en arrancar.
- DataBridge atiende una petición de Python a la vez.
- No guarda nada: no tiene base de datos.

---

Hecho por **[José Hurtado](https://github.com/JoshRivas313)** · Licencia [MIT](LICENSE)
