# API

[Volver al README](../README.md) · [Entrada y salida de cada ruta](MODELADO_API.md)

Base: `http://127.0.0.1:8091`

| Método y ruta | Qué hace | Correcto |
|---|---|---|
| `POST /api/v1/csv-analyses` | Analiza un CSV | `200` JSON |
| `POST /api/v1/csv-cleanups` | Devuelve el CSV limpio | `200` CSV |
| `GET /api/v1/runtime` | Información del Python en marcha | `200` JSON |
| `GET /actuator/health` | Si está listo | `200` con `UP` |

Swagger: `/swagger-ui.html`. El contrato también está en [`openapi.yaml`](../04-databridge-api/solution/openapi.yaml).

## Errores

Siguen el estándar RFC 9457 (`application/problem+json`):

```json
{
  "type": "urn:databridge:problem:invalid-csv-structure",
  "title": "Invalid CSV",
  "status": 400,
  "detail": "Required columns are missing: product, quantity, price",
  "instance": "/api/v1/csv-analyses",
  "code": "INVALID_CSV_STRUCTURE"
}
```

Un programa debe fijarse en `code`, que no cambia. `detail` es para personas.

| Código | `code` | Cuándo |
|---|---|---|
| `400` | `EMPTY_FILE` | El archivo está vacío |
| `400` | `MISSING_FILE_PART` | Falta el campo `file` |
| `400` | `INVALID_CSV_STRUCTURE` | Faltan columnas, están repetidas o no es un CSV en UTF-8 |
| `400` | `INVALID_MULTIPART` | El formulario no se puede leer |
| `404` | `NOT_FOUND` | La ruta no existe |
| `405` | `METHOD_NOT_ALLOWED` | El método no corresponde a esa ruta |
| `406` | `NOT_ACCEPTABLE` | Pides un formato que no existe |
| `413` | `FILE_TOO_LARGE` | Pesa más de 10 MB |
| `415` | `UNSUPPORTED_MEDIA_TYPE` | No es un formulario o el archivo no es CSV |
| `500` | `PYTHON_EXECUTION_ERROR`, `INTERNAL_ERROR` | Error inesperado |
| `503` | `RUNTIME_UNAVAILABLE`, `RUNTIME_BUSY` | Python está arrancando u ocupado |
