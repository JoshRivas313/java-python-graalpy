# C: Java que llama a FastAPI

[Volver a Mediciones](../README.md)

Recibe el mismo formulario que DataBridge en el puerto `8102` y envía el CSV a FastAPI (`8101`). No valida nada a propósito: mide el viaje extra por la red.

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\spring-fastapi-gateway-1.0.0.jar
```
