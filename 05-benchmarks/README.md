# 5. Mediciones

[Volver al README](../README.md) · [Ver los resultados](../docs/MEDICIONES.md)

| Forma | Qué corre | Preparación |
|---|---|---|
| A | Python normal con pandas | [`cpython`](cpython/) |
| B | GraalPy sin Java | [`graalpy-standalone`](graalpy-standalone/) |
| C | Java que llama a FastAPI | [`fastapi`](fastapi/) y [`spring-fastapi`](spring-fastapi/) |
| D | DataBridge | [`solution`](../04-databridge-api/solution/) |

Las cuatro usan el mismo `csv_analyzer.analyze` y los mismos archivos.

## Repetirlas

Está preparado para Windows. Prepara las cuatro formas y, desde esta carpeta:

```powershell
$py = ".\cpython\.venv\Scripts\python"
& $py scripts\orchestrate.py env
& $py scripts\orchestrate.py scripts      # A y B
& $py scripts\orchestrate.py http D
& $py scripts\orchestrate.py http C
& $py scripts\orchestrate.py compat
& $py scripts\orchestrate.py finalize     # escribe results/
```

Cierra antes los programas pesados.

## Cómo se midió

- A y B: 10 llamadas por archivo.
- C y D: 20 peticiones con 1.000 y 10.000 filas, y 3 con 100.000.
- Varios clientes: 40 peticiones con 1, 4 y 8 a la vez.
- Memoria: la que Windows asigna a cada proceso.

## Lo que se intentó con el compilador de GraalPy

| Intento | Resultado |
|---|---|
| Temurin 25 | Funciona, pero no fue más rápido |
| GraalVM CE 25.0.2 | GraalPy 25.3.4.1 lo rechaza al arrancar |
| Modo aislado | Acelera bucles de Python puro, pero pandas fue más lento |
| Oracle GraalVM 25 | No se probó |

Las mediciones son anteriores a los límites de cantidad y precio de `csv_processor.py`. Con estos archivos los resultados son los mismos.
