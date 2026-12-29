# Mediciones

[Volver al README](../README.md)

El mismo análisis hecho de cuatro formas, en una laptop con Windows y Oracle JDK 22.

| Forma | Cómo funciona |
|---|---|
| A | Python normal con pandas |
| B | GraalPy sin Java |
| C | Java llama por HTTP a FastAPI: dos programas |
| D | DataBridge: Java con GraalPy dentro, un programa |

A y B son llamadas directas a una función; C y D son peticiones HTTP. **Solo se comparan A con B y C con D.**

## Tiempo mediano

| Filas | A | B | C | D |
|---|---|---|---|---|
| 1.000 | 18 ms | 681 ms | 35 ms | 362 ms |
| 10.000 | 60 ms | 4,3 s | 79 ms | 1,0 s |
| 100.000 | 480 ms | 32,7 s | 513 ms | 7,8 s |

## Arranque y memoria

| | C (dos programas) | D (un programa) |
|---|---|---|
| Hasta estar listo | 6 s FastAPI y 8 s Java | 86 s |
| Memoria después de la carga | 364 MB en total | 2.213 MB |

## Ocho clientes a la vez

Con 40 peticiones de 1.000 filas, C respondió todas. D respondió 5 y rechazó 35 con `503`, porque atiende de una en una.

## Qué se concluye

- Con este trabajo, GraalPy es bastante más lento y usa más memoria.
- Su ventaja es tener **un solo programa**, sin red de por medio.
- Una parte de la diferencia viene de que GraalPy corrió sin su compilador, que no se pudo activar en este equipo. Repetirlo con Java 25 no lo mejoró, y el modo aislado fue más lento.

## Qué tan fiable es

Se midió una sola vez por caso y en un solo equipo. Diferencias menores al doble no significan nada. Los datos sin procesar están en [`05-benchmarks/results`](../05-benchmarks/results), y ahí mismo se comprueba que las cuatro formas dan el mismo resultado.

[Cómo repetirlas](../05-benchmarks/README.md)
