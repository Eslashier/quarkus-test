# 8. Consumir una API externa (REST Client) y manejar errores

> Ejemplo real del proyecto: llamar a la [PokeAPI](https://pokeapi.co) desde nuestra API.
> En NestJS sería `HttpModule` + axios. En Quarkus es el **REST Client**.

```
GET /api/pokemon?limite=5     → { "total": 1351, "nombres": ["bulbasaur", "ivysaur", ...] }
GET /api/pokemon/pikachu      → { "id": 25, "nombre": "pikachu", "alturaCm": 40, "pesoKg": 6.0, ... }
GET /api/pokemon/noexiste     → 404 { "status": 404, "error": "No encontrado", "mensaje": "...", "traceId": "..." }
```

## 8.1 El flujo

La misma estructura que con la base de datos, pero con un **client** donde antes iba el **repository**:

```
PokemonController  →  ObtenerPokemonUseCase  →  PokeApiClient  →  pokeapi.co
(HTTP de entrada)     (reglas de negocio)        (HTTP de salida)
```

| Archivo | Qué hace |
|---|---|
| [client/PokeApiClient.java](../src/main/java/org/acme/client/PokeApiClient.java) | La interfaz del cliente HTTP |
| [client/dto/](../src/main/java/org/acme/client/dto/) | El formato de **la PokeAPI** (`PokeApiLista`, `PokeApiPokemon`) |
| [client/PokeApiConfig.java](../src/main/java/org/acme/client/PokeApiConfig.java) | Las variables obligatorias y sus reglas |
| [client/PokeApiArranque.java](../src/main/java/org/acme/client/PokeApiArranque.java) | Valida esa configuración al arrancar |
| [usecase/ListarPokemonUseCase.java](../src/main/java/org/acme/usecase/ListarPokemonUseCase.java), [ObtenerPokemonUseCase.java](../src/main/java/org/acme/usecase/ObtenerPokemonUseCase.java) | Llaman al cliente y devuelven **nuestro** formato |
| [usecase/dto/](../src/main/java/org/acme/usecase/dto/) | **Nuestro** formato de respuesta (`PokemonResponse`, `PokemonListaResponse`) |
| [controller/PokemonController.java](../src/main/java/org/acme/controller/PokemonController.java) | Los endpoints `/api/pokemon` |
| [controller/dto/ListarPokemonQuery.java](../src/main/java/org/acme/controller/dto/ListarPokemonQuery.java) | Los query params como DTO |
| [utils/ManejadorDeErrores.java](../src/main/java/org/acme/utils/ManejadorDeErrores.java) | Convierte excepciones en respuestas HTTP |

## 8.2 El cliente: una interfaz que parece un controlador

```java
@RegisterRestClient(configKey = "pokeapi")
@Path("/pokemon")
public interface PokeApiClient {

    @GET
    PokeApiLista listar(@QueryParam("limit") int limit, @QueryParam("offset") int offset);

    @GET
    @Path("/{nombre}")
    PokeApiPokemon obtener(@PathParam("nombre") String nombre);
}
```

- Es una **interfaz sin código**: Quarkus genera la implementación que hace las peticiones, igual que con `listAll()` de Panache.
- Usa **las mismas anotaciones que un controlador** (`@Path`, `@GET`, `@QueryParam`, `@PathParam`), pero al revés: un controlador **recibe** peticiones, y el cliente las **hace**.
- Cada método se declara como cualquier método de Java: **tipo que devuelve, nombre y parámetros** (`PokeApiLista listar(int limit, int offset)`). En TypeScript el tipo va al final: `listar(limit: number, offset: number): PokeApiLista`.
- El tipo que devuelve dice en qué se convierte el JSON de la respuesta (Jackson).
- **`configKey = "pokeapi"`** conecta la interfaz con su configuración: todo lo que empieza con `quarkus.rest-client.pokeapi.`.

Qué pasa al llamar `pokeApiClient.obtener("pikachu")`:

1. Arma la URL: `https://pokeapi.co/api/v2` (del `.env`) + `/pokemon` + `/pikachu`.
2. Hace `GET` y **espera la respuesta**: es bloqueante, como la BD (ver doc 07). Por eso no hay `async/await`.
3. Si responde 200, convierte el JSON a `PokeApiPokemon`.
4. Si responde 4xx o 5xx, lanza `WebApplicationException`, como axios cuando rechaza la promesa.

Se inyecta con `@RestClient`:

```java
public ObtenerPokemonUseCase(@RestClient PokeApiClient pokeApiClient) { ... }
```

Eso **no** es instanciar: no hay `new`. Es inyección por constructor, igual que `constructor(private readonly x: X)` en NestJS. Java solo es más largo porque no tiene el atajo `private readonly`.

## 8.3 Variables obligatorias y validadas (el "Joi" de Quarkus)

### Lo que queríamos

1. La URL y el timeout salen **solo del `.env`**, sin valores por defecto.
2. Si falta alguna, o tiene un valor inválido (como `POKEAPI_URL=hola`), **la app no arranca**.

### Lo que hay que saber: Quarkus no tiene un Joi

En Node, `process.env` son strings sin tipo, y Joi sirve para declarar y validar todo en un solo lugar. Quarkus no trae una librería así. Lo más cercano es `@ConfigMapping` con anotaciones de validación.

### Cómo quedó

**`.env`**
```
POKEAPI_URL=https://pokeapi.co/api/v2
POKEAPI_TIMEOUT_MS=10000
```

**`application.properties`**
```properties
# Sin ":defecto" -> obligatorias
pokeapi.url=${POKEAPI_URL}
pokeapi.timeout-ms=${POKEAPI_TIMEOUT_MS}

# El cliente usa esos valores
quarkus.rest-client.pokeapi.url=${pokeapi.url}
quarkus.rest-client.pokeapi.connect-timeout=${pokeapi.timeout-ms}
quarkus.rest-client.pokeapi.read-timeout=${pokeapi.timeout-ms}
```

**`PokeApiConfig.java`**: el "esquema", con las reglas.
```java
@ConfigMapping(prefix = "pokeapi")
public interface PokeApiConfig {

    @URL                    // como Joi.string().uri()
    String url();

    @Min(100) @Max(60000)   // como Joi.number().min(100).max(60000)
    int timeoutMs();
}
```

| En el mapping | Significa |
|---|---|
| `String url();` | Obligatoria |
| `Optional<String> url();` | Opcional |
| `@WithDefault("10000") int timeoutMs();` | Con valor por defecto |

**`PokeApiArranque.java`**: hace que se valide **al arrancar**.
```java
@ApplicationScoped
public class PokeApiArranque {
    void alArrancar(@Observes StartupEvent evento, PokeApiConfig config) {
        Log.infof("PokeAPI configurada: %s (timeout %d ms)", config.url(), config.timeoutMs());
    }
}
```

### ¿Por qué hace falta `PokeApiArranque`?

Porque **el REST Client lee su configuración recién la primera vez que se usa**. Sin `PokeApiArranque`, la app arrancaba igual sin las variables, y fallaba recién en la primera llamada a `/api/pokemon`. Lo probamos.

Un `@ConfigMapping` solo se valida cuando **alguien lo usa**. `PokeApiArranque` lo usa al arrancar (`@Observes StartupEvent`, como `onModuleInit` en NestJS), y eso obliga a validarlo en ese momento.

### Lo que se ve cuando falla

| `.env` | Resultado |
|---|---|
| Sin `POKEAPI_URL` | No arranca: `SRCFG00011: Could not expand value POKEAPI_URL in property pokeapi.url` |
| `POKEAPI_URL=hola` | No arranca: `Configuration validation failed: pokeapi.url debe ser un URL válido` |
| Todo bien | Arranca y muestra `PokeAPI configurada: https://pokeapi.co/api/v2 (timeout 10000 ms)` |

> **En modo dev**, después del error siguen saliendo logs (por ejemplo, de Hibernate). **No es la app arrancando**: es el modo dev, que levanta lo mínimo para esperar a que corrijas el `.env` o el código y reintentar solo. Lo dice la última línea: *"Attempting to start live reload endpoint to recover from previous Quarkus startup failure"*. En ese momento Hibernate **no se conecta a la BD**: por eso muestra `Database JDBC URL [undefined/unknown]`.
>
> **En producción** (`java -jar`) no existe ese modo: si la configuración es inválida, el proceso termina.

## 8.4 Timeouts

Están en el `.env` (`POKEAPI_TIMEOUT_MS`) y se aplican con dos propiedades:

| Propiedad | Qué mide |
|---|---|
| `connect-timeout` | Cuánto esperar para **conectarse** a pokeapi.co |
| `read-timeout` | Ya conectado, cuánto esperar **la respuesta** |

Son timeouts **de la llamada a la PokeAPI**, no de nuestra API. Si vencen, el cliente lanza `ProcessingException` (*"The timeout of ... ms has been exceeded"*), como el `ECONNABORTED` de axios.

**La otra forma** (la probamos y la quitamos): dejarlo fijo en el código con `@Timeout(10000)` sobre cada método. Viene en la extensión `quarkus-smallrye-fault-tolerance`, que también trae `@Retry`, `@CircuitBreaker` y `@Fallback`. Diferencias:

| | Propiedades (lo actual) | `@Timeout` |
|---|---|---|
| Dónde | `.env` / `application.properties` | Fijo en el código |
| Cambiarlo | Sin recompilar | Cambiar el código y desplegar |
| Qué mide | Conectar y esperar respuesta, por separado | El tiempo **total** del método |
| Por método | No, aplica a todo el cliente | Sí |

> Si se usan las dos, **gana la que corta primero**.

## 8.5 Query params como DTO (`@BeanParam`)

En vez de recibir cada query param suelto, se agrupan en un record:

```java
public record ListarPokemonQuery(

        @QueryParam("limite")
        @DefaultValue("20")
        @Min(value = 1, message = "El límite debe ser al menos 1")
        @Max(value = 100, message = "El límite no puede ser mayor a 100")
        int limite,

        @QueryParam("desde")
        @DefaultValue("0")
        @Min(value = 0, message = "'desde' no puede ser negativo")
        int desde) {
}
```

```java
@GET
public PokemonListaResponse listar(@BeanParam @Valid ListarPokemonQuery query) { ... }
```

| NestJS | Quarkus |
|---|---|
| `@Query() query: ListarPokemonQuery` | `@BeanParam @Valid ListarPokemonQuery query` |
| `limite = 20` + `@IsOptional()` | `@DefaultValue("20")` |
| `@Type(() => Number)` para convertir | Automático por el tipo `int` (`?limite=abc` → 400) |
| `ValidationPipe` | `@Valid` |

## 8.6 Los casos de uso devuelven la respuesta ya mapeada

```java
// Controlador: solo HTTP
public PokemonResponse obtener(@PathParam("nombre") String nombre) {
    return obtenerPokemonUseCase.ejecutar(nombre);
}
```

El caso de uso convierte el formato de la PokeAPI al nuestro (`PokemonResponse.desde(...)`): nombres en español y unidades normales (la PokeAPI da decímetros y hectogramos). Así el formato externo **no sale del caso de uso**.

Dónde viven los DTOs, para que las dependencias apunten siempre hacia abajo (`controller → usecase → client/repository`):

| Carpeta | Qué contiene | Quién lo arma |
|---|---|---|
| `controller/dto/` | Lo que **entra**: `CrearSaludoRequest`, `ListarPokemonQuery` | El controlador, desde HTTP |
| `usecase/dto/` | Lo que **sale**: `SaludoResponse`, `PokemonResponse`, `PokemonListaResponse` | El caso de uso |
| `client/dto/` | El formato de la API externa | El REST Client |

### `::` no es un casteo

```java
.map(PokemonResponse::desde)          // es lo mismo que:
.map(pokemon -> PokemonResponse.desde(pokemon))
```

Es una **referencia a método**: pasar una función como valor, como `.map(PokemonResponse.desde)` en TypeScript. Se usa donde se espera una función (`.map`, `.filter` en listas u `Optional`). Si tienes un valor directo, llamas la función tú mismo: `PokemonResponse.desde(valor)`.

## 8.7 Errores: excepción propia + exception mapper

"Si no existe, es un error" es una **regla de negocio**, así que la decide el caso de uso. Pero el caso de uso no debería saber de HTTP. Por eso son dos piezas:

**1. El caso de uso lanza una excepción propia**, sin HTTP:
```java
if (e.getResponse().getStatus() == 404) {
    throw new RecursoNoEncontradoException("No existe el pokémon " + nombreNormalizado);
}
```

**2. Un exception mapper la traduce a 404**. Es el `@Catch()` de NestJS:
```java
public class ManejadorDeErrores {

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> noEncontrado(RecursoNoEncontradoException e) {
        return RestResponse.status(RestResponse.Status.NOT_FOUND,
                new ErrorResponse(404, "No encontrado", e.getMessage(), traceIdActual()));
    }
}
```

La respuesta incluye el **trace id**, para buscar esa petición en los logs:
```json
{ "status": 404, "error": "No encontrado", "mensaje": "No existe el pokémon noexiste", "traceId": "..." }
```

`RecursoNoEncontradoException` está en `usecase/exception/` y sirve para cualquier caso de uso.

### ¿Una excepción no manejada tumba Quarkus?

**No.** En Node, un error que nadie atrapa (`uncaughtException`) puede matar el proceso. En Quarkus cada petición corre en su hilo, envuelta en un `try/catch` del framework: **solo esa petición falla con 500**, y la app sigue funcionando.

| Modo | Respuesta a un error no manejado |
|---|---|
| dev | 500 con el detalle y el stack trace |
| prod | 500 genérico, sin detalles; el error completo queda en el log |

Lo que sí detiene a Quarkus: fallar **al arrancar** (configuración inválida, BD caída), quedarse sin memoria o `System.exit()`.

## 8.8 Pruebas sin llamar a la API real

[PokemonControllerTest.java](../src/test/java/org/acme/controller/PokemonControllerTest.java) reemplaza el cliente por uno falso con **Mockito** (dependencia `quarkus-junit-mockito`):

```java
@InjectMock
@RestClient
PokeApiClient pokeApiClient;

@Test
void obtieneUnPokemon() {
    when(pokeApiClient.obtener("pikachu")).thenReturn(new PokeApiPokemon(25, "pikachu", ...));
    given().when().get("/api/pokemon/Pikachu").then().statusCode(200);
}
```

Es como `overrideProvider(...).useValue(mock)` en NestJS. Así las pruebas no fallan si la PokeAPI está caída o lenta.

> VS Code puede mostrar un aviso amarillo: *"The Rest Client object should have the @Inject annotation"*. Es un falso positivo de la extensión de Quarkus, que no reconoce `@InjectMock`. Se puede ignorar.

> Las pruebas también necesitan `POKEAPI_URL` y `POKEAPI_TIMEOUT_MS`, porque `PokeApiArranque` las valida al arrancar. En tu equipo las toman del `.env`. En un CI sin `.env` habría que definirlas.

## 8.9 Resumen

| Quiero... | Cómo |
|---|---|
| Llamar a una API externa | Interfaz con `@RegisterRestClient(configKey = "...")` + anotaciones de Jakarta REST |
| Usarla | `@RestClient` en el constructor |
| URL y timeouts | `quarkus.rest-client.<configKey>.url / connect-timeout / read-timeout` |
| Variables obligatorias | Sin `:defecto` + `@ConfigMapping` leído al arrancar (`@Observes StartupEvent`) |
| Reglas en las variables | `@URL`, `@Min`, `@Max` en el `@ConfigMapping` |
| Query params como DTO | `@BeanParam @Valid` |
| "No encontrado" | El caso de uso lanza `RecursoNoEncontradoException`; `ManejadorDeErrores` devuelve 404 |
| Probar sin la API real | `@InjectMock @RestClient` + `when(...).thenReturn(...)` |
