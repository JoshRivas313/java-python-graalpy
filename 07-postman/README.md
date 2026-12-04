# 07 · Postman / Newman

Collection with 13 requests (55 assertions) for DataBridge (`04-databridge-api`), plus a local environment (`baseUrl=http://127.0.0.1:8091`).

## Import in Postman
Import `databridge.collection.json` and `local.environment.json`. File uploads use paths relative to
Postman's working directory: set it to the **repo root** (Settings → Working directory).

## Run with Newman
1. Start DataBridge on port 8091 (see `04-databridge-api/solution/README.md`) and wait until `/actuator/health` is `UP`.
2. From the repo root, generate the oversized file (needed by the 413 request; git-ignored):
   ```
   python 06-datasets/generate_datasets.py --oversized
   ```
3. Run Newman (`npm install --prefix 07-postman/.newman newman` once; `.newman/` is git-ignored):
   ```
   07-postman/.newman/node_modules/.bin/newman run 07-postman/databridge.collection.json -e 07-postman/local.environment.json --working-dir . --timeout-request 120000
   ```

Last run (single run, Newman 6.2.3, Node 22, DataBridge on JDK 22): 13 requests, 55 assertions, 0 failed.
The 100k-row requests take several seconds each (see `05-benchmarks`), hence the longer request timeout.
