# Pendientes

## Mañana (2026-12-04): conectar una base de datos con Hibernate ORM + Panache

Objetivo: guardar y leer datos de PostgreSQL siguiendo la estructura `controller → usecase → repository`.

- [ ] Revisar que **Podman** funcione (lo necesita Dev Services para levantar PostgreSQL solo)
- [ ] Agregar las extensiones:
  ```powershell
  quarkus ext add hibernate-orm-panache jdbc-postgresql flyway rest-jackson
  ```
- [ ] Configurar la conexión en `application.properties`:
  - En **dev y test**: sin URL, para que **Dev Services** levante un PostgreSQL en un contenedor.
  - En **prod**: URL, usuario y contraseña desde variables de entorno (`${DB_URL}`, `${DB_USER}`, `${DB_PASSWORD}`).
- [ ] **Migraciones con Flyway** (no hay DBA: los cambios de tablas viven en el repo como SQL versionado):
  - `quarkus.flyway.migrate-at-start=true`: se aplican solas al arrancar, en todos los entornos.
  - Primer archivo: `src/main/resources/db/migration/V1__crear_tabla_saludo.sql`
  - Regla: **nunca editar** una migración ya aplicada; cada cambio es un archivo nuevo (`V2__...`, `V3__...`).
- [ ] **Hibernate NO toca las tablas**, solo las **valida** (`validate`): si una `@Entity` no coincide con lo que crearon las migraciones, la app no arranca y dice qué falta. Verificar el nombre exacto de la propiedad en Quarkus 4 (`quarkus.hibernate-orm.schema-management.strategy` o `quarkus.hibernate-orm.database.generation`).
  - Probar a propósito: agregar un campo a la entidad **sin** migración y ver el error. Luego agregar `V2__...sql` y ver que arranca.
- [ ] Crear las carpetas y clases:
  - `entity/Saludo.java`: `@Entity`
  - `repository/SaludoRepository.java`: `PanacheRepository<Saludo>`
  - Usar el repositorio desde `SaludarUseCase` (con `@Transactional` al escribir)
  - Endpoints en `GreetingController`: `POST /api/saludos` (crear) y `GET /api/saludos` (listar)
- [ ] Pruebas: que crear y listar funcionen
- [ ] Documentar en `docs/07-base-de-datos.md`: conexión, Dev Services, Flyway (cómo nombrar y escribir migraciones), modo `validate`, por qué NO usar `update` (equivale a `synchronize: true` de TypeORM: renombrar crea columnas nuevas, borrar no borra, sin historial), entidad, repositorio, transacciones, hilos bloqueantes vs reactivo vs hilos virtuales.

## Después

- [ ] **Hibernate Validator**: `quarkus ext add hibernate-validator`, DTO con `@NotBlank`/`@Email`, `@Valid` en el controlador, ver el 400 automático
- [ ] **Exception mapper** (`@ServerExceptionMapper`): errores en JSON que incluyan el trace id
- [ ] **Interceptor CDI** (`@Interceptor` + `@AroundInvoke`): medir cuánto tarda cada caso de uso
- [ ] Probar los **hilos virtuales** (`@RunOnVirtualThread`)
- [ ] Decidir si `utils/` pasa a `shared/` cuando haya más filtros, mappers e interceptores

## Documentación pendiente

- [ ] Actualizar `05-estructura-del-codigo.md`: todavía habla de `GreetingResource`; explicar la nueva estructura `controller/`, `usecase/`, `utils/`, la inyección (`@ApplicationScoped`, `@Inject`, por constructor, qué pasa sin la anotación) y los scopes
- [ ] Crear un doc de **logs y trace id**: `Log`, niveles, formato, MDC, `TraceIdFilter`
- [ ] Crear un doc de **capas** (NestJS → Quarkus): middleware, guards, interceptors, pipes, exception filters
- [ ] Revisar las teclas de la consola de dev (`h`) y corregir el doc 02 si alguna no coincide
- [ ] Probar `quarkus create app` y `quarkus ext add` y corregir el doc 01 si hace falta
