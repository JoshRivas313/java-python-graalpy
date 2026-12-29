# DataBridge: solución

[Volver a DataBridge](../README.md)

Necesitas Java 22 o superior.

```powershell
.\mvnw.cmd -DskipTests package
java --enable-native-access=ALL-UNNAMED "-Dpolyglot.engine.WarnInterpreterOnly=false" -jar target\databridge-api-1.0.0.jar
```

Prueba el ejemplo:

```powershell
curl.exe -F "file=@..\..\06-datasets\sales-dirty.csv;type=text/csv" http://127.0.0.1:8091/api/v1/csv-analyses
```

Swagger: http://127.0.0.1:8091/swagger-ui.html · Pruebas: `.\mvnw.cmd test`

## Por qué existe la carpeta `python-env`

La crea la compilación y contiene Python, pandas y los módulos `.py`. No van dentro del jar porque en Windows numpy y pandas no cargaron desde ahí.

## Modo aislado (opcional, solo Windows)

```powershell
.\mvnw.cmd -Pisolate -DskipTests package
```

Añade unos 99 MB y se activa con `--databridge.runtime.isolate=true`. Ejecuta Python como imagen nativa. En nuestras mediciones fue más lento, por eso está apagado.
