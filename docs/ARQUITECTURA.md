# Arquitectura

[Volver al README](../README.md)

## El repositorio

| Carpeta | Qué contiene |
|---|---|
| `01` a `03` | Laboratorios cortos |
| `04-databridge-api` | La API: `starter` con ejercicios y `solution` completa |
| `05-benchmarks` | Las cuatro formas comparadas y sus resultados |
| `06-datasets` | Datos de prueba |
| `07-postman` | Peticiones de prueba |

Cada proyecto se compila por separado; no hay un `pom.xml` común.

## DataBridge

```mermaid
flowchart TD
    C[controller] --> V[validation]
    C --> S[service]
    S --> G[GraalPyExecutor]
    G --> P[csv_analyzer.py, csv_cleaner.py y runtime_info.py]
    P --> R[csv_processor.py: reglas]
    C -.->|errores| E[exception]
```

| Paquete | Qué hace |
|---|---|
| `controller` | Recibe la petición y responde; no tiene reglas |
| `validation` | Revisa el archivo antes de llamar a Python |
| `service` | Pide el trabajo a Python y arma la respuesta |
| `runtime` | `GraalPyExecutor`, el único que toca GraalPy, y el estado de salud |
| `dto/response` | La forma de las respuestas |
| `exception` | Convierte cada error en una respuesta clara |
| `web` | Pone un `X-Request-ID` a cada petición |
| `resources/python` | Los módulos de Python |

## Por qué no hay varios hilos de Python

numpy y pandas incluyen código nativo, y solo un contexto de GraalPy por programa puede cargarlo. Por eso hay un hilo, un contexto y una cola. Atender más peticiones a la vez exigiría levantar más copias del programa.

## Seguridad

- El texto del CSV nunca se ejecuta: viaja como argumento.
- El nombre del archivo se limpia y no se usa en las cabeceras.
- En el CSV limpio, las celdas que empiezan con `=`, `+`, `-` o `@` llevan un `'` delante para que Excel no las ejecute.
- Los errores no muestran rutas ni código.
