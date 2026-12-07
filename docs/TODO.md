# Pendientes

## 2026-12-04: base de datos con Hibernate ORM + Panache

Objetivo: guardar y leer datos de PostgreSQL siguiendo la estructura `controller → usecase → repository`.

- [x] Podman + `docker-compose` (instalado con mise) + `compose.yaml` con PostgreSQL 17 y pgAdmin
- [x] Extensiones: `hibernate-orm-panache`, `jdbc-postgresql`, `rest-jackson`
- [x] Conexión: dev y prod con las variables del `.env`; **test con Dev Services** (PostgreSQL temporal en Podman)
- [x] **Sin migraciones** (como en el proyecto del trabajo): Hibernate crea y actualiza las tablas desde las `@Entity`
  - `quarkus.hibernate-orm.schema-management.strategy=update` (dev y prod), `drop-and-create` en test
  - Se probó Flyway + `validate` y se quitó. Lo aprendido: `validate` detecta columnas faltantes (`Schema validation: missing column [autor] in table [saludo]`)
- [x] `entity/Saludo`, `repository/SaludoRepository`, `usecase/CrearSaludoUseCase` (`@Transactional`), `usecase/ListarSaludosUseCase`, `controller/SaludoController` (`POST` y `GET /api/saludos`) con DTOs en `controller/dto/`
- [x] Pruebas: `SaludoControllerTest` (crear y listar). Las pruebas usan un puerto aleatorio (`quarkus.http.test-port=0`)
- [ ] Hacerlo tú, para ver cómo se comporta `update`:
  1. Agregar `public String autor;` a `Saludo` → Hibernate agrega la columna `autor` sola
  2. Renombrarlo a `escritor` → Hibernate crea una columna **nueva** `escritor`; `autor` sigue ahí con sus datos
  3. Borrar el campo → la columna se queda en la tabla
  4. Ver todo en pgAdmin
- [ ] Documentar en `docs/08-base-de-datos.md` (el 07 quedó para hilos): compose + pgAdmin, conexión, Dev Services, entidad, repositorio, transacciones, estrategias de esquema (`update`, `drop-and-create`, `validate`, `none`) y los riesgos de `update` (renombrar crea columnas nuevas, borrar no borra, sin historial), cuidados para producción (backup antes de desplegar, cambios destructivos con SQL manual), y una nota sobre Flyway por si algún día se usan migraciones. Campo nuevo NOT NULL en tabla con datos: sin default falla el ALTER (aviso en el log y 500 en todo); con `@ColumnDefault` funciona; sin default sensato, hacerlo en pasos a mano. Hibernate Validator en el DTO.

## Después

- [x] **Hibernate Validator**: extensión agregada, `CrearSaludoRequest` con `@NotBlank`/`@Size`, `@Valid` en el controlador, 400 automático (campo `usuario`). Falta documentarlo en un doc.
- [ ] **Exception mapper** (`@ServerExceptionMapper`): errores en JSON que incluyan el trace id
- [ ] **Interceptor CDI** (`@Interceptor` + `@AroundInvoke`): medir cuánto tarda cada caso de uso
- [x] Probar los **hilos virtuales**: `SaludoController` (worker, `/api/saludos`) vs `SaludoHilosVirtualesController` (virtual, `/api/saludos-virtuales`); documentado en el doc 07
- [ ] Quitar los `Log.infof("... corre en: ...")` de los dos controladores cuando ya no hagan falta para el experimento
- [x] **Smart App Control** de Windows bloqueaba `mise.exe` (2026-12-07): se desactivó y mise volvió a funcionar
- [ ] Agregar a "problemas comunes" del doc 01: *"Una directiva de Control de aplicaciones bloqueó este archivo"* → Smart App Control bloquea mise
- [ ] Decidir si `utils/` pasa a `shared/` cuando haya más filtros, mappers e interceptores

## Documentación pendiente

- [ ] Actualizar `05-estructura-del-codigo.md`: todavía habla de `GreetingResource`; explicar la nueva estructura `controller/`, `usecase/`, `utils/`, la inyección (`@ApplicationScoped`, `@Inject`, por constructor, qué pasa sin la anotación) y los scopes
- [ ] Crear un doc de **logs y trace id**: `Log`, niveles, formato, MDC, `TraceIdFilter`
- [ ] Crear un doc de **capas** (NestJS → Quarkus): middleware, guards, interceptors, pipes, exception filters
- [ ] Revisar las teclas de la consola de dev (`h`) y corregir el doc 02 si alguna no coincide
- [ ] Probar `quarkus create app` y `quarkus ext add` y corregir el doc 01 si hace falta
