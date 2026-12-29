# Flujos

[Volver al README](../README.md)

## Analizar un CSV

```mermaid
sequenceDiagram
    actor C as Cliente
    participant J as Java
    participant H as Hilo de Python
    participant P as pandas
    C->>J: sales-dirty.csv
    J->>J: ¿Tamaño, tipo y texto correctos?
    J->>H: analyze(texto)
    H->>P: Leer, quitar repetidas y validar
    P-->>H: Totales
    H-->>J: Resultado convertido a Java
    J-->>C: JSON
```

## Qué filas se quitan

1. Se leen las columnas `product`, `quantity` y `price`; las demás se ignoran.
2. Se quitan las repetidas y se conserva la primera.
3. Se quitan las inválidas: sin producto, con una cantidad que no sea un entero entre 1 y 1.000.000, o con un precio que no esté entre 0 y 1.000.000.000.
4. Con las que quedan se calculan el total, el promedio y el producto que más vendió.

Los límites existen porque, sin ellos, un número gigante daba ventas negativas o infinitas.

## Cuando hay muchas peticiones

```mermaid
flowchart TD
    A[Llega una petición] --> B{¿Python está listo?}
    B -->|no| C[503 RUNTIME_UNAVAILABLE]
    B -->|sí| D{¿Hay sitio en la cola?}
    D -->|no| E[503 RUNTIME_BUSY]
    D -->|sí| F{¿Esperó más de 10 s?}
    F -->|sí| E
    F -->|no| G[Se procesa]
```

Las dos respuestas `503` incluyen `Retry-After: 5`.
