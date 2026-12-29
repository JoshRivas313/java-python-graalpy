# Instalación

[Volver al README](../README.md)

## Qué necesitas

| Para | Necesitas |
|---|---|
| Paso 1 | Python 3.13 |
| Pasos 2 y 3 | Java 21 o superior |
| DataBridge | **Java 22 o superior** e internet la primera vez |

Maven no hace falta: cada proyecto trae el suyo (`mvnw`). En Windows usa `.\mvnw.cmd`; en Linux y macOS, `./mvnw`.

**¿Por qué Java 22?** pandas usa código nativo, y GraalPy solo puede cargarlo desde esa versión. Con Java 21, la compilación se detiene con un aviso.

## Levantar DataBridge

Windows (PowerShell):

```powershell
cd 04-databridge-api\solution
.\mvnw.cmd -DskipTests package
java --enable-native-access=ALL-UNNAMED "-Dpolyglot.engine.WarnInterpreterOnly=false" -jar target\databridge-api-1.0.0.jar
```

Linux o macOS:

```bash
cd 04-databridge-api/solution
./mvnw -DskipTests package
java --enable-native-access=ALL-UNNAMED -Dpolyglot.engine.WarnInterpreterOnly=false -jar target/databridge-api-1.0.0.jar
```

La primera compilación tarda varios minutos porque instala pandas en la carpeta `python-env/`. Ejecuta el jar desde la carpeta del proyecto, o indica dónde está con `--databridge.python-env=RUTA`.

Cuando http://127.0.0.1:8091/actuator/health diga `UP`, abre http://127.0.0.1:8091/swagger-ui.html.

## Configuración

Está en [`application.yml`](../04-databridge-api/solution/src/main/resources/application.yml).

| Propiedad | Valor | Para qué |
|---|---|---|
| `server.port` | `8091` | Puerto |
| `databridge.python-env` | `python-env` | Carpeta con Python y pandas |
| `databridge.csv.max-rows` | `200000` | Máximo de filas |
| `databridge.runtime.queue-capacity` | `4` | Peticiones que pueden esperar |
| `databridge.runtime.queue-wait` | `10s` | Espera máxima en la cola |
| `databridge.runtime.request-timeout` | `120s` | Tiempo máximo total |

## Si algo falla

| Qué ves | Qué hacer |
|---|---|
| «DataBridge necesita JDK 22 o superior» | Instala Java 22 o superior y apunta `JAVA_HOME` a él |
| `503` con `RUNTIME_UNAVAILABLE` | Python está arrancando; en la laptop de las mediciones tardó algo más de un minuto |
| `503` con `RUNTIME_BUSY` | Hay demasiadas peticiones; espera los segundos de `Retry-After` |
| El estado se queda en `DOWN` | Comprueba que existe `python-env/` donde ejecutas el jar |

## Pruebas

```bash
./mvnw test
```

DataBridge tiene 40 pruebas que arrancan GraalPy y pandas de verdad, sin simularlos.

## Versiones comprobadas

- Windows 11 con Oracle JDK 22 y con Temurin 25.
- Linux con OpenJDK 25.
- GraalPy 25.3.4.1, pandas 3.0.3 y Spring Boot 3.5.16.

GraalVM CE 25.0.2 **no** funciona con esta versión de GraalPy: la rechaza al arrancar.
