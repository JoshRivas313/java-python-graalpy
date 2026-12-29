# Peticiones de Postman

[Volver al README](../README.md)

13 peticiones con 55 comprobaciones para DataBridge.

## Con Postman

1. Importa `databridge.collection.json` y `local.environment.json`.
2. En **Settings → Working directory**, elige la carpeta principal del repositorio.
3. Arranca DataBridge y ejecuta la colección.

## Con Newman

Desde la carpeta principal, con DataBridge en marcha:

```bash
python 06-datasets/generate_datasets.py --oversized
npm install --prefix 07-postman/.newman newman
07-postman/.newman/node_modules/.bin/newman run 07-postman/databridge.collection.json -e 07-postman/local.environment.json --working-dir . --timeout-request 120000
```

El primer comando crea un archivo de más de 10 MB para probar el error `413`.
