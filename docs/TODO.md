# Pendientes

## 2026-12-04: base de datos con Hibernate ORM + Panache

Objetivo: guardar y leer datos de PostgreSQL siguiendo la estructura `controller → usecase → repository`.

- [x] Podman + `docker-compose` (instalado con mise) + `compose.yaml` con PostgreSQL 17 y pgAdmin
- [x] Extensiones: `hibernate-orm-panache`, `jdbc-postgresql`, `rest-jackson`
- [x] Conexión: dev y prod con las variables del `.env`; **test con Dev Services** (PostgreSQL temporal en Podman)
- [x] **Sin migraciones** (como en el proyecto del trabajo): Hibernate crea y actualiza las tablas desde las `@Entity`
  - `quarkus.hibernate-orm.schema-management.strategy=update` (dev y prod), `drop-and-create` en test
  - Se probó Flyway + `validate` y se quitó. Lo aprendido: `validate` detecta columnas faltantes (`Schema validation: missing column [autor] in table [saludo]`)
- [x] `entity/Saludo`, `repository/SaludoRepository`, `usecase/CrearSaludoUseCase` (`@Transactional`), `usecase/ListarSaludosUseCase`, `controller/SaludoController` (`POST` y `GET /api/saludos`) con DTOs: lo que entra (`*Request`, `*Query`) en `controller/dto/`; lo que sale (`*Response`) en `usecase/dto/`, porque los casos de uso devuelven la respuesta ya mapeada
- [x] Pruebas: `SaludoControllerTest` (crear y listar). Las pruebas usan un puerto aleatorio (`quarkus.http.test-port=0`)
- [ ] Hacerlo tú, para ver cómo se comporta `update`:
  1. Agregar `public String autor;` a `Saludo` → Hibernate agrega la columna `autor` sola
  2. Renombrarlo a `escritor` → Hibernate crea una columna **nueva** `escritor`; `autor` sigue ahí con sus datos
  3. Borrar el campo → la columna se queda en la tabla
  4. Ver todo en pgAdmin
- [ ] Documentar en `docs/10-base-de-datos.md` (07 = hilos, 08 = API externa, 09 = reactividad): compose + pgAdmin, conexión, Dev Services, entidad, repositorio, transacciones, estrategias de esquema (`update`, `drop-and-create`, `validate`, `none`) y los riesgos de `update` (renombrar crea columnas nuevas, borrar no borra, sin historial), cuidados para producción (backup antes de desplegar, cambios destructivos con SQL manual), y una nota sobre Flyway por si algún día se usan migraciones. Campo nuevo NOT NULL en tabla con datos: sin default falla el ALTER (aviso en el log y 500 en todo); con `@ColumnDefault` funciona; sin default sensato, hacerlo en pasos a mano. Hibernate Validator en el DTO.

## 2026-12-07: consumir una API externa (PokeAPI)

- [x] Extensión `rest-client-jackson`; `client/PokeApiClient` (interfaz con `@RegisterRestClient(configKey = "pokeapi")`) y sus DTOs en `client/dto/`
- [x] URL y timeout **obligatorios** desde el `.env` (`POKEAPI_URL`, `POKEAPI_TIMEOUT_MS`, sin defaults), validados al arrancar con `PokeApiConfig` (`@ConfigMapping` + `@URL`/`@Min`/`@Max`) y `PokeApiArranque` (`@Observes StartupEvent`)
- [x] `ListarPokemonUseCase`, `ObtenerPokemonUseCase`, `PokemonController` (`GET /api/pokemon?limite=&desde=`, `GET /api/pokemon/{nombre}`); query params como DTO (`ListarPokemonQuery` con `@BeanParam`)
- [x] Los casos de uso devuelven la respuesta ya mapeada; los `*Response` se movieron a `usecase/dto/`
- [x] "No encontrado": `RecursoNoEncontradoException` (en `usecase/exception/`) + `ManejadorDeErrores` (`@ServerExceptionMapper`) → 404 en JSON con trace id
- [x] Pruebas con `quarkus-junit-mockito` (`@InjectMock @RestClient`): no llaman a la API real
- [x] Documentado en el doc 08
- [ ] Mapper "atrapa-todo" en `ManejadorDeErrores`: errores inesperados → 500 con nuestro formato y trace id (sin romper los 404/405/400 que Quarkus ya maneja)
- [ ] Timeout o caída de la API externa (`ProcessingException`) → 504/502 en vez de 500
- [ ] Valores de `POKEAPI_URL`/`POKEAPI_TIMEOUT_MS` en `application-test.properties`, para que las pruebas no dependan del `.env` (CI)
- [ ] Ideas: mandar el trace id a la API externa en un header (`@ClientHeaderParam` o un filtro), caché con `quarkus-cache`, `@Retry`/`@CircuitBreaker` (fault tolerance)

## 2026-12-07: reactividad (`Uni` y `Multi`)

- [x] `ReactivoController`: `GET /api/reactivo/pokemon/{nombre}` (`Uni`, con `obtenerUni` en `PokeApiClient`) y `GET /api/reactivo/csv` (`Multi` como Server-Sent Events, lee `datos/entrenadores.csv`)
- [x] Pruebas en `ReactivoControllerTest` (Uni ok, Uni con 404, Multi)
- [x] Documentado en el doc 09
- [ ] (Opcional) Endpoint `GET /api/pokemon/comparar?a=&b=` con `Uni` + `@RunOnVirtualThread` + `.await()` para ver la combinación funcionando
- [ ] (Opcional) Ejemplo de Kafka con Dev Services: un endpoint que publique y un consumidor (`@Incoming`) que guarde en la BD
- [ ] (Opcional) Procesar un CSV contra un "CRM" (JSONPlaceholder) en segundo plano: tablas `proceso`/`proceso_fila` con estados e intentos, cron con `@Scheduled` y `Multi` con `.merge(n)` (diseño en el doc 09, sección 9.10)

## Temas para un servicio en producción

### Imprescindibles
- [ ] **Health checks** (`quarkus-smallrye-health`): `/q/health/live` y `/q/health/ready`, con chequeos automáticos de BD y Kafka. Para que Kubernetes sepa si la app está viva y lista (como `@nestjs/terminus`)
- [ ] **Documentación de la API** (`quarkus-smallrye-openapi`): OpenAPI generado desde los controladores y DTOs, y Swagger UI en `/q/swagger-ui` (como `@nestjs/swagger`, pero sin decoradores extra)
- [ ] **Seguridad**: autenticación con `quarkus-oidc` (Keycloak, Azure AD...) o `smallrye-jwt`, y permisos con `@RolesAllowed("admin")` (como guards + Passport)
- [ ] **Manejo de errores completo**: mapper atrapa-todo en `ManejadorDeErrores` (ver la sección de la PokeAPI)

### Muy recomendables
- [ ] **Trazabilidad distribuida** (`quarkus-opentelemetry`): seguir una petición entre servicios (API → Kafka → otro servicio → BD). Reemplaza el `TraceIdFilter` hecho a mano y propaga el trace id solo en el REST Client y en Kafka. **Clave con varios microservicios y Kafka**
- [ ] **Métricas** (`quarkus-micrometer-registry-prometheus`): peticiones por segundo, tiempos, errores, uso del pool de conexiones, en `/q/metrics` para Grafana
- [ ] **Logs en JSON** (`quarkus-logging-json`, solo en prod): para Elastic, Loki o Datadog
- [ ] **Resiliencia** (`quarkus-smallrye-fault-tolerance`): `@Retry`, `@CircuitBreaker`, `@Timeout`, `@Fallback` al llamar a otros servicios
- [ ] **Apagado ordenado** (`quarkus.shutdown.timeout`): terminar las peticiones y mensajes en curso antes de apagar, para no cortar nada al desplegar
- [ ] **CORS** (`quarkus.http.cors.*`): que el frontend pueda llamar a la API

### Para el despliegue
- [ ] **Imagen de contenedor**: los Dockerfiles de `src/main/docker/`, o `quarkus-container-image-jib` (sin Dockerfile)
- [ ] **Imagen nativa** con GraalVM (`./mvnw package -Pnative`): arranque en milisegundos y menos memoria. Compila lento y algunas librerías dan problemas
- [ ] **Secretos**: en producción, Secrets de Kubernetes como variables de entorno, o Vault (no un `.env`)

### Prioridad sugerida para el proyecto del trabajo (Kafka, varios servicios, sin DBA)
1. OpenTelemetry
2. Health checks
3. Seguridad (`@RolesAllowed` vs guards de NestJS)

## Después

- [x] **Hibernate Validator**: extensión agregada, `CrearSaludoRequest` con `@NotBlank`/`@Size`, `@Valid` en el controlador, 400 automático (campo `usuario`). Falta documentarlo en un doc.
- [x] **Exception mapper** (`@ServerExceptionMapper`): errores en JSON que incluyan el trace id (`ManejadorDeErrores`, por ahora solo 404; ver la sección de la PokeAPI)
- [ ] **Interceptor CDI** (`@Interceptor` + `@AroundInvoke`): medir cuánto tarda cada caso de uso
- [x] Probar los **hilos virtuales**: `SaludoController` (worker, `/api/saludos`) vs `SaludoHilosVirtualesController` (virtual, `/api/saludos-virtuales`); documentado en el doc 07
- [ ] Quitar los `Log.infof("... corre en: ...")` de los dos controladores cuando ya no hagan falta para el experimento
- [x] **Smart App Control** de Windows bloqueaba `mise.exe` (2026-12-07): se desactivó y mise volvió a funcionar
- [ ] Agregar a "problemas comunes" del doc 01: *"Una directiva de Control de aplicaciones bloqueó este archivo"* → Smart App Control bloquea mise
- [ ] Decidir si `utils/` pasa a `shared/` cuando haya más filtros, mappers e interceptores

## Documentación pendiente

- [ ] Actualizar `05-estructura-del-codigo.md`: todavía habla de `GreetingResource`; explicar la nueva estructura `controller/`, `usecase/`, `utils/`, la inyección (`@ApplicationScoped`, `@Inject`, por constructor, qué pasa sin la anotación) y los scopes
- [ ] Crear un doc de **logs y trace id**: `Log`, niveles, formato, MDC, `TraceIdFilter`
- [ ] Crear un doc de **capas** (NestJS → Quarkus): middleware, guards, interceptors, pipes, exception filters (los exception filters ya están explicados en el doc 08)
- [ ] Doc 05: inyección por constructor vs `@Inject` en campo (no es instanciar; Java no tiene el atajo `private readonly`), y `@RequestScoped` vs `Scope.REQUEST` de NestJS
- [ ] Revisar las teclas de la consola de dev (`h`) y corregir el doc 02 si alguna no coincide
- [ ] Probar `quarkus create app` y `quarkus ext add` y corregir el doc 01 si hace falta
