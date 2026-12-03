# Scenario C (Java side) – Spring Boot gateway

Receives the same multipart request as DataBridge on `:8102` and forwards the CSV over HTTP to FastAPI (`:8101`),
reusing connections. It does no validation on purpose: it measures the extra network hop.

```powershell
.\mvnw.cmd -DskipTests package
java -jar target\spring-fastapi-gateway-1.0.0.jar
```
