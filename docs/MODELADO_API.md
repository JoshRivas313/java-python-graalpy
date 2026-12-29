# Modelado de la API

[Volver al README](../README.md) · [Lista de rutas y errores](API.md)

Cada ruta con su **URL**, su **entrada** y su **salida**. Las respuestas son reales.

## Analizar un CSV

**URL:** `POST /api/v1/csv-analyses`

**Entrada:** formulario `multipart/form-data`

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `file` | archivo CSV | sí | UTF-8, máximo 10 MB, con las columnas `product`, `quantity` y `price` |

```bash
curl -F "file=@06-datasets/sales-dirty.csv;type=text/csv" http://127.0.0.1:8091/api/v1/csv-analyses
```

**Salida:** `200 OK`

```json
{
  "fileName": "sales-dirty.csv",
  "summary": { "originalRows": 6, "validRows": 3, "removedRows": 3 },
  "quality": { "duplicateRows": 1, "invalidRows": 2 },
  "analytics": { "totalSales": 5325.0, "averageSale": 1775.0, "topProduct": "Laptop" }
}
```

Si no queda ninguna fila válida, los totales son `0.0` y `topProduct` es `null`.

**Errores:** `400`, `406`, `413`, `415`, `500`, `503`.

## Limpiar un CSV

**URL:** `POST /api/v1/csv-cleanups`

**Entrada:** la misma que para analizar.

```bash
curl -F "file=@06-datasets/sales-dirty.csv;type=text/csv" http://127.0.0.1:8091/api/v1/csv-cleanups
```

**Salida:** `200 OK` · `Content-Type: text/csv` · `Content-Disposition: attachment; filename="sales-cleaned.csv"`

```csv
product,quantity,price,amount
Laptop,2,2500,5000
Mouse,5,50,250
USB,3,25,75
```

**Errores:** los mismos que al analizar, siempre en JSON.

## Ver qué Python está corriendo

**URL:** `GET /api/v1/runtime`

**Entrada:** ninguna.

**Salida:** `200 OK`

```json
{
  "implementation": "graalpy",
  "pythonVersion": "3.13.14",
  "pandasVersion": "3.0.3",
  "javaVersion": "25.0.5.1",
  "javaPid": 24101,
  "pythonPid": 24101,
  "embedded": true
}
```

`embedded` es `true` cuando Java y Python comparten el mismo proceso.

**Errores:** `406`, `503`.

## Por qué está hecha así

- **Las rutas son sustantivos:** se pide un análisis (`csv-analyses`), no «analizar».
- **`POST` responde `200` y no `201`:** no se guarda nada, así que no hay un recurso nuevo que consultar después.
- **Dos rutas y no una con opciones:** cada una devuelve un formato distinto.
- **`/v1` en la ruta:** permite cambiar la forma de las respuestas sin romper a quien ya la usa.
- **`503` con `Retry-After`:** le dice al cliente que el problema es temporal y cuándo volver.
