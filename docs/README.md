# Aprendiendo Quarkus: índice

Léelos en orden:

1. [Preparar tu computador y crear un proyecto](01-crear-proyecto.md): instalar Java, mise y el Quarkus CLI; ver versiones; crear un proyecto nuevo; problemas comunes.
2. [Arrancar el proyecto](02-arrancar-el-proyecto.md): modo dev, recarga automática, modo producción.
3. [Cómo funcionan las dependencias](03-dependencias.md): el `pom.xml`, la carpeta `.m2`, el BOM, cómo agregar una dependencia.
4. [Plugins y comandos de Maven](04-plugins-y-comandos.md): plugin vs dependencia, fases y goals, dónde está definido `quarkus:dev`.
5. [Estructura del código, el `main` y Jakarta](05-estructura-del-codigo.md): por qué no hay `main`, `GreetingResource` línea por línea, qué es Jakarta EE.
6. [Configuración](06-configuracion.md): `application.properties`, `.env`, variables de entorno, perfiles, puerto y prefijo de la API.
7. [Hilos: bloqueante, event loop e hilos virtuales](07-hilos-bloqueo-y-virtuales.md): por qué no hay `await`, worker vs event loop, el pool de conexiones, `@RunOnVirtualThread` con el experimento del log.
8. [Consumir una API externa y manejar errores](08-api-externa.md): REST Client (PokeAPI), variables obligatorias y validadas (el "Joi" de Quarkus), timeouts, query params como DTO, excepciones propias y exception mapper, pruebas con Mockito.
9. [Reactividad: `Uni`, `Multi` y streams](09-reactividad-uni-multi.md): qué son, la pereza, el ejemplo del pokémon (`Uni`) y del CSV como stream (`Multi` + SSE), `Uni` + hilos virtuales, llamadas en paralelo, Kafka, y el diseño para procesar un CSV contra un CRM.

📋 [Pendientes](TODO.md): lo que falta hacer y documentar.

## Chuleta rápida

| Quiero... | Comando |
|-----------|---------|
| Crear un proyecto | `quarkus create app org.acme:mi-app --extension=rest` |
| Arrancar en modo dev | `quarkus dev` o `.\mvnw.cmd quarkus:dev` |
| Compilar | `.\mvnw.cmd compile` |
| Correr las pruebas | `.\mvnw.cmd test` |
| Empaquetar para producción | `.\mvnw.cmd package` |
| Agregar una extensión | `quarkus ext add <nombre>` |
| Ver el árbol de dependencias | `.\mvnw.cmd dependency:tree` |
| Ver versiones | `quarkus --version`, `java -version`, `mise ls` |
| Recargar el PATH en la terminal | `Update-Env` (ver doc 01, paso 2.2) |
| Cambiar el puerto | `PORT=7777` en `.env` (ver doc 06) |
| Arrancar en otro puerto solo una vez | `quarkus dev "-Dquarkus.http.port=9090"` |

## Este proyecto

- Arranca en **http://localhost:7777** (puerto definido en `.env`).
- Los endpoints llevan el prefijo **`/api`**: el de ejemplo está en http://localhost:7777/api/hello
- Endpoints: `/api/saludos` (BD, hilos worker), `/api/saludos-virtuales` (BD, hilos virtuales), `/api/pokemon` (API externa), `/api/reactivo/pokemon/{nombre}` (`Uni`), `/api/reactivo/csv` (`Multi` como stream: `curl -N`).
- Variables **obligatorias** en el `.env` (ver `.env.example`): las de la BD, más `POKEAPI_URL` y `POKEAPI_TIMEOUT_MS`. Si falta alguna, la app no arranca.
