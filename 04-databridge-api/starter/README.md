# DataBridge: ejercicios

[Volver a DataBridge](../README.md)

La API está casi completa. Te faltan **5 piezas** y una prueba con Postman. El proyecto compila desde el principio; las pruebas te dicen qué falta.

Necesitas Java 22 o superior. Compila una vez:

```powershell
.\mvnw.cmd -DskipTests package
```

| # | Archivo | Qué hacer | Cómo sabes que funciona |
|---|---|---|---|
| 1 | `runtime/GraalPyExecutor.java` | Llama a la función de Python (`getMember` y `execute`) y convierte el resultado | `GET /api/v1/runtime` deja de dar 500 |
| 2 | `service/CsvAnalysisService.java` | Lee el diccionario de Python con `getHashValue` y arma `AnalysisResponse` | `POST /api/v1/csv-analyses` devuelve los números |
| 3 | `validation/CsvFileValidator.java` | Rechaza contenido binario (carácter NUL) | Pasa `CsvFileValidatorTest` |
| 4 | `resources/python/csv_processor.py` | Marca las filas repetidas con pandas | `sales-dirty.csv` da `duplicateRows: 1` |
| 5 | `service/RuntimeService.java` | `embedded` es verdadero si los dos procesos son el mismo | `/runtime` muestra `embedded: true` |
| 6 | [`07-postman`](../../07-postman/) | Importa la colección y ejecuta **Analyze dirty CSV** | Todo sale en verde |

Si cambias un archivo de Python, vuelve a compilar o cópialo en `python-env/src/`.

**Resultado esperado con `sales-dirty.csv`:** 6 filas, 1 repetida, 2 inválidas, 3 válidas, total 5325, promedio 1775 y Laptop como producto principal.

Terminaste cuando `.\mvnw.cmd test` sale en verde.
