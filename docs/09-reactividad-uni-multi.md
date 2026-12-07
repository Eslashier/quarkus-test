# 9. Reactividad: `Uni`, `Multi` y streams

> Ejemplos reales del proyecto, en [ReactivoController.java](../src/main/java/org/acme/controller/ReactivoController.java):
> - `GET /api/reactivo/pokemon/{nombre}` → **`Uni`**: consulta a la PokeAPI, reactiva
> - `GET /api/reactivo/csv` → **`Multi`**: las filas de un CSV, enviadas una por una (stream)

## 9.1 Qué son

Programación reactiva = **"cuando llegue el dato, haz esto"** en vez de **"espera el dato y sigue"**. En Quarkus se usa con la librería **Mutiny**:

| Quarkus (Mutiny) | Spring (Reactor) | JavaScript | Qué representa |
|---|---|---|---|
| `Uni<T>` | `Mono<T>` | `Promise<T>` / un `Observable` que emite una vez | **Un** valor (o un error) que llegará después |
| `Multi<T>` | `Flux<T>` | `Observable<T>` (RxJS) / stream | **Muchos** valores que van llegando en el tiempo, y al final "terminé" o un error |

### Un `Multi` no son "muchos `Uni`"

- **Muchos `Uni`** (`List<Uni<T>>`) son como **varios pedidos a domicilio**: independientes, cada uno llega cuando llega y puede fallar solo. Es como un `Promise[]`.
- **Un `Multi`** es como **una cinta transportadora**: **una sola** cosa a la que te suscribes, por la que pasan ítems **en orden**, con **una** señal de fin o de error.

```
Muchos Uni:   Uni 1: ─────────●          Un Multi:   ──●──●────●──●───●──|
              Uni 2: ───●                              ítems en orden      una sola señal de fin
              Uni 3: ──────────────✖
```

| | `List<Uni<T>>` | `Multi<T>` |
|---|---|---|
| Cuántas "cosas" | Muchas, independientes | **Una**: un flujo |
| Orden | Cada uno llega cuando llega | En secuencia |
| Fin y errores | Cada uno por su cuenta | **Una** señal para todo el flujo |
| Cuántos ítems | Los sabes de antemano | Pueden ser infinitos (un tópico de Kafka) |
| *Backpressure* | No | Sí: el consumidor puede pedir "mándame de a 10" |

Se pueden convertir entre sí:

```java
Uni<List<T>> lista = multi.collect().asList();   // esperar todos los ítems en una lista
Multi<T> uno = uni.toMulti();                    // un Uni como Multi de un ítem
```

## 9.2 Son perezosos (lo más importante)

**Un `Uni` o un `Multi` no hacen nada hasta que alguien se suscribe.** Son una **receta**, no el resultado.

```java
Uni<PokemonResponse> receta = pokeApiClient.obtenerUni("pikachu")   // 1. ARMAR: no sale nada todavía
        .map(PokemonResponse::desde);

receta.subscribe().with(                                             // 2. SUSCRIBIRSE: ahora sale la petición
        pokemon -> Log.info("Llegó " + pokemon.nombre()),            // 3a. cuando llega el valor
        error   -> Log.error("Falló: " + error.getMessage()));       // 3b. si falla
```

| | Promise (JS) | `Uni` |
|---|---|---|
| Cuándo arranca | Al crearla | Al **suscribirse** |
| Si no la usas | Se ejecuta igual | **No se ejecuta nunca**, y no hay ningún error |
| Si la usas dos veces | La operación ocurre una vez | **Se ejecuta dos veces** (dos peticiones) |
| Reintentar | Imposible: ya es el resultado | `retry()` vuelve a cocinar la receta entera |

**¿Quién se suscribe en un endpoint?** **Quarkus.** Tú armas el `Uni`, lo **devuelves**, y Quarkus se suscribe, espera sin bloquear y responde. Es como devolver un `Observable` desde un controlador de NestJS.

```
1. llega la petición
2. Quarkus llama a tu método
3. tu método ARMA el Uni y lo devuelve      (todavía no sale nada a pokeapi.co)
4. Quarkus SE SUSCRIBE                      (ahora sí sale la petición)
5. llega la respuesta → .map(...) → Quarkus responde el JSON
```

Entre el paso 3 y el 4 pasan microsegundos. A nivel de endpoint funciona como esperas; la pereza importa **dentro** del método:
- un `Uni` que armas y no devuelves ni combinas no se ejecuta;
- un `Log` escrito después de armar el `Uni` se imprime **antes** de que salga la petición.

> "Perezoso" no es lo mismo que "a demanda". Todo endpoint corre **a demanda**: cuando llega una petición. Dentro de la petición, el código normal se ejecuta **línea por línea, al llegar a cada una**. Solo `Uni`, `Multi` y `Observable` esperan a la suscripción.

## 9.3 Ejemplo de `Uni`: consultar un pokémon

[ObtenerPokemonReactivoUseCase.java](../src/main/java/org/acme/usecase/ObtenerPokemonReactivoUseCase.java):

```java
// Bloqueante (ObtenerPokemonUseCase): ya tengo el valor
PokemonResponse r = PokemonResponse.desde(pokeApiClient.obtener(nombre));

// Reactivo: el valor llegará después
return pokeApiClient.obtenerUni(nombre)          // Uni<PokeApiPokemon>
        .map(PokemonResponse::desde)             // .then(...)
        .onFailure(this::esNoEncontrado)         // .catch(...) solo para 404
        .transform(e -> new RecursoNoEncontradoException("No existe el pokémon " + nombre));
```

- En el cliente, solo cambia el tipo de retorno: `PokeApiPokemon obtener(...)` es bloqueante, `Uni<PokeApiPokemon> obtenerUni(...)` es reactivo. Quarkus genera las dos versiones.
- `this::esNoEncontrado` es una referencia a un método de la misma clase, igual que `error -> this.esNoEncontrado(error)`.
- El 404 sigue funcionando con el mismo `ManejadorDeErrores`.

Log real: todo en el **event loop**, y el hilo quedó libre mientras esperaba a la PokeAPI:

```
armando el Uni para 'pikachu' en: vert.x-eventloop-thread-1
Llegó pikachu en: vert.x-eventloop-thread-1
```

## 9.4 Ejemplo de `Multi`: un CSV enviado como stream

[LeerCsvUseCase.java](../src/main/java/org/acme/usecase/LeerCsvUseCase.java) lee [datos/entrenadores.csv](../src/main/resources/datos/entrenadores.csv), 10 líneas:

```java
Multi.createFrom().items(this::leerLineas)     // Multi<String>: una línea por ítem
        .skip().first()                         // salta el encabezado
        .map(FilaCsv::desdeLinea)               // cada línea -> FilaCsv
        .onItem().call(... delayIt().by(PAUSA)) // pausa de 300 ms, SOLO para ver el flujo
        .runSubscriptionOn(...WorkerPool())     // leer un archivo es bloqueante: en un worker
```

El archivo **nunca se carga entero en memoria**: cada línea se lee, se convierte y se envía antes de leer la siguiente.

El endpoint lo devuelve como **Server-Sent Events**:

```java
@GET
@Path("/csv")
@Produces(MediaType.SERVER_SENT_EVENTS)             // "respondo como stream de eventos"
@RestStreamElementType(MediaType.APPLICATION_JSON)  // cada evento es un JSON
public Multi<FilaCsv> csv() { ... }
```

Resultado real (`curl -N http://localhost:7777/api/reactivo/csv`), con la hora de llegada de cada evento:

```
  362 ms  data:{"entrenador":"Ash","pokemon":"pikachu","nivel":25}
  661 ms  data:{"entrenador":"Misty","pokemon":"starmie","nivel":30}
  970 ms  data:{"entrenador":"Brock","pokemon":"onix","nivel":28}
  ...
 3147 ms  data:{"entrenador":"Lance","pokemon":"dragonite","nivel":55}
```

Las filas **llegan de a una**, en **una sola respuesta HTTP** que queda abierta. El `-N` hace que curl muestre cada evento apenas llega.

## 9.5 Server-Sent Events (SSE)

Es HTTP normal: el servidor **no cierra la respuesta** y va escribiendo de a poco. Es lo que usan ChatGPT y Claude para escribir la respuesta palabra por palabra.

```
HTTP/1.1 200 OK
Content-Type: text/event-stream

data:{"entrenador":"Ash",...}

data:{"entrenador":"Misty",...}
```

**¿Quién cierra la conexión?** La vida de la conexión es la vida del `Multi`:

| Situación | Qué pasa |
|---|---|
| El `Multi` termina (se acabaron las filas) | Quarkus cierra la respuesta |
| El `Multi` falla | Quarkus cierra la respuesta |
| El cliente se va (cierra la pestaña, corta el curl) | Quarkus cancela la suscripción y deja de leer el archivo |
| El `Multi` no termina nunca (notificaciones, Kafka) | Queda abierta hasta que el cliente se vaya |

**En el frontend** se consume con `EventSource`, que viene en el navegador:

```js
const eventos = new EventSource('http://localhost:7777/api/reactivo/csv');
eventos.onmessage = (e) => console.log('llegó', JSON.parse(e.data));
```

> ⚠️ `EventSource` **se reconecta solo** cuando el servidor cierra. Con un flujo que termina, como el CSV, hay que llamar `eventos.close()` al terminar, o mandar un evento final "fin" desde el servidor. Si no, lo pide una y otra vez.

> En producción, los balanceadores y proxies pueden cortar conexiones que pasan un rato sin datos. Para streams infinitos se manda un evento vacío cada tantos segundos (*heartbeat*).

| | SSE | WebSockets | Respuesta normal |
|---|---|---|---|
| Dirección | Servidor → cliente | Ambas | Una respuesta y se cierra |
| Reconexión | Automática | La programas tú | No aplica |
| Ideal para | Notificaciones, progreso, texto que se genera de a poco | Chat, juegos, colaboración en vivo | CRUD |

En NestJS es lo mismo con `@Sse()` devolviendo un `Observable`.

## 9.6 Ventajas y desventajas (igual que RxJS)

**Ventajas**
1. **Operadores listos**: timeout, reintentos con espera, valor por defecto, cada uno en una línea.
   ```java
   uni.ifNoItem().after(Duration.ofSeconds(2)).fail()
      .onFailure().retry().withBackOff(Duration.ofMillis(200)).atMost(3)
      .onFailure().recoverWithItem(valorPorDefecto);
   ```
2. **Cancelación**: si ya nadie espera el resultado, la operación se detiene. Una Promise sigue hasta el final.
3. **Perezosos y reutilizables**: la receta se puede pasar, reintentar o no ejecutar nunca.
4. **Valores en el tiempo**: streams, eventos, Kafka, WebSockets. Es donde **no hay reemplazo**.
5. **Combinar fuentes**: `Uni.combine().all()` (como `Promise.all`), `Uni.combine().any()` (como `Promise.any`).

**Desventajas**: curva de aprendizaje (muchos operadores), código más difícil de leer y depurar (los stack traces muestran la librería y no tu código), sorpresas por la pereza, y es **contagioso**: si una capa devuelve `Uni`, las de arriba también.

## 9.7 ¿Cuándo usarlo en un proyecto bloqueante?

| Situación | ¿Reactivo? |
|---|---|
| CRUD con base de datos | No: bloqueante normal |
| Llamar a otras APIs | No, o `Uni` puntual con `.await()` |
| Varias llamadas en paralelo, con timeout o reintentos | **`Uni` + `.await()`** |
| Notificaciones en vivo (SSE, WebSockets) | Sí, `Multi` |
| Procesar Kafka como flujo | Sí, `Multi` (pero no es obligatorio, ver 9.9) |

### `Uni` dentro de código bloqueante, con `.await()`

```java
public Resumen ejecutar() {   // método bloqueante normal
    var resultado = Uni.combine().all()
            .unis(pokeApiClient.obtenerUni("pikachu"), pokeApiClient.obtenerUni("charmander"))  // en paralelo
            .asTuple()
            .await().atMost(Duration.ofSeconds(5));   // como await Promise.all, con límite

    return new Resumen(resultado.getItem1(), resultado.getItem2());
}
```

### `Uni` + hilos virtuales: la mejor combinación

El `Uni` **coordina** (paralelo, timeout, reintentos) y el hilo virtual hace que **esperar sea barato**: el `.await()` no ocupa un hilo real.

```java
@Path("/pokemon")
@RunOnVirtualThread
public class PokemonController {

    @GET
    @Path("/comparar")
    public Comparacion comparar(@QueryParam("a") String a, @QueryParam("b") String b) {
        var r = Uni.combine().all().unis(pokeApiClient.obtenerUni(a), pokeApiClient.obtenerUni(b))
                .asTuple()
                .ifNoItem().after(Duration.ofSeconds(5)).fail()
                .await().indefinitely();          // en un hilo virtual, esperar es barato
        return new Comparacion(r.getItem1(), r.getItem2());
    }
}
```

| Forma | Paralelo | Esperar barato | Puedes usar la BD |
|---|---|---|---|
| Bloqueante normal, en serie | No | No | Sí |
| `CompletableFuture` + executor de hilos virtuales | Sí | Sí | Sí |
| Endpoint 100 % reactivo (devuelve `Uni`) | Sí | Sí | **No** (Hibernate ORM es bloqueante) |
| **Hilo virtual + `Uni` + `.await()`** | **Sí** | **Sí** | **Sí** |

> ⚠️ **Cuidados**
> - **Hibernate ORM es bloqueante**: no se puede usar en un endpoint que devuelve `Uni`, porque corre en el event loop. Opciones: endpoint bloqueante + `.await()`, `@Blocking` en el endpoint, o Hibernate Reactive (no recomendado para este caso).
> - **`.await()` solo en hilos que pueden esperar** (virtuales o workers). En el event loop, Quarkus lanza un error.
> - **`.await().indefinitely()` espera para siempre**: ponle un límite (`.ifNoItem().after(...)` o `.await().atMost(...)`).

## 9.8 Tres llamadas en paralelo solo con hilos virtuales

Sin `Uni`, con `CompletableFuture` (el `Promise` de Java) y un executor de hilos virtuales:

```java
try (var hilos = Executors.newVirtualThreadPerTaskExecutor()) {
    var pikachu    = CompletableFuture.supplyAsync(() -> pokeApiClient.obtener("pikachu"), hilos);
    var charmander = CompletableFuture.supplyAsync(() -> pokeApiClient.obtener("charmander"), hilos);
    var bulbasaur  = CompletableFuture.supplyAsync(() -> pokeApiClient.obtener("bulbasaur"), hilos);

    CompletableFuture.allOf(pikachu, charmander, bulbasaur).join();   // await Promise.all
    return List.of(pikachu.join(), charmander.join(), bulbasaur.join());
}
```

Si cada llamada tarda 1 s, en serie serían 3 s y así ~1 s. Hay que tener en cuenta:
1. **Los errores llegan envueltos** en `CompletionException`. Hay que desenvolverlos con `getCause()` para que `ManejadorDeErrores` los reconozca.
2. **El trace id (MDC) no viaja solo** a los hilos nuevos.
3. **Si una falla, las demás siguen.** `StructuredTaskScope`, que cancela las demás, todavía es experimental en Java 21.

## 9.9 Kafka: ¿hace falta reactividad?

**No.** Kafka se usa con SmallRye Reactive Messaging, pero los consumidores pueden ser **bloqueantes normales**:

```java
@Incoming("saludos")           // escucha el canal "saludos" (un tópico)
@RunOnVirtualThread            // o @Blocking: código bloqueante normal
public void consumir(SaludoEvento evento) {
    crearSaludoUseCase.ejecutar(evento.mensaje(), evento.usuario());   // el mismo caso de uso que el controlador
}
```

```java
@Inject @Channel("saludos-creados") Emitter<SaludoEvento> emitter;
emitter.send(evento);          // publicar
```

- Es un **punto de entrada más**, como un controlador (`@EventPattern` en NestJS).
- Con **Dev Services**, en dev y en pruebas Quarkus levanta un Kafka temporal en Podman.
- Lo reactivo (`Multi`) solo hace falta para procesar el tópico como flujo, o con mucho volumen y *backpressure* fino.

**Lo que sí importa con Kafka** (más que la reactividad):

| Tema | Por qué |
|---|---|
| Qué pasa si el método falla | Se configura con `failure-strategy`: `fail`, `ignore` o `dead-letter-queue` (manda el mensaje fallido a otro tópico) |
| Cuándo se confirma el mensaje | Al terminar el método sin error. Si falla a mitad, puede volver a llegar |
| Mensajes repetidos | Kafka puede entregar el mismo mensaje dos veces: la lógica debe tolerarlo (idempotencia) |

## 9.10 Caso real: procesar un CSV llamando a un CRM y guardando en la BD

> Esto quedó **conversado, no implementado**.

Por cada línea del CSV: crear el contacto en un CRM (API externa, lenta, con límites de uso) y guardar el resultado en la BD.

```
for normal, en serie:        10.000 filas × 500 ms = 83 minutos
todo a la vez:               10.000 peticiones juntas → el CRM te bloquea (rate limit)
Multi con .merge(5):         de a 5 a la vez → 17 minutos, sin saturar el CRM ni la memoria
```

```java
.onItem().transformToUni(this::procesarFila).merge(5)   // máximo 5 filas a la vez

private Uni<ResultadoFila> procesarFila(FilaCsv fila) {
    return crmClient.crearContactoUni(fila)
            .ifNoItem().after(Duration.ofSeconds(5)).fail()                       // timeout por fila
            .onFailure().retry().withBackOff(Duration.ofMillis(500)).atMost(2)    // reintentos por fila
            .onItem().transformToUni(idCrm -> guardarEnBd(fila, idCrm))          // BD en un worker
            .map(id -> ResultadoFila.ok(fila, id))
            .onFailure().recoverWithItem(e -> ResultadoFila.error(fila, e.getMessage()));  // una fila mala no detiene el resto
}
```

- `.merge(5)` no mantiene el orden. `.concatenate()` sí, pero procesa de a una.
- Si el CRM creó el contacto pero no respondió a tiempo, el reintento lo **duplica**: hay que buscar antes si existe, o usar un identificador único.

### Mejor aún: proceso en segundo plano con estados en la BD

Para procesos largos, no conviene tener la petición abierta. El patrón (el mismo que usaste en Node):

```
POST /api/procesos (sube el CSV)
  └─ en UNA transacción: crea el proceso + una fila PENDIENTE por cada línea
  └─ responde 202 Accepted { "id": 123, "estado": "PENDIENTE" }

Cron (@Scheduled, cada X segundos)
  └─ toma un lote de filas PENDIENTE o ERROR con intentos < máximo
  └─ las procesa de a N a la vez (Multi con .merge(N)); cada una queda OK, o ERROR con intentos + 1
  └─ al agotar los intentos: FALLIDA; si un proceso ya no tiene pendientes: TERMINADO

GET /api/procesos/123
  └─ { "estado": "EN_PROCESO", "total": 10000, "ok": 4230, "errores": 12, "pendientes": 5758 }
```

- **Persistir las filas primero** hace que un reinicio de la app no pierda nada: el siguiente ciclo del cron retoma lo que quedó pendiente.
- Con **varias instancias** de la app, hay que evitar que dos tomen la misma fila: `SELECT ... FOR UPDATE SKIP LOCKED` en PostgreSQL. Con Kafka, viene resuelto.
- Si no hace falta progreso en vivo, el endpoint puede ser bloqueante normal: **no** necesita devolver `Uni`.
- Si el procesamiento se arranca desde código (sin cron), uno se suscribe **a mano** al `Multi` (`.subscribe().with(...)`). Es uno de los pocos casos en que te suscribes tú, porque nadie lo devuelve a Quarkus.

## 9.11 Resumen

| Quiero... | Cómo |
|---|---|
| Un valor asíncrono | `Uni<T>` |
| Muchos valores en el tiempo | `Multi<T>` |
| Que se ejecute | Devolverlo desde el endpoint (Quarkus se suscribe) o `.subscribe().with(...)` |
| Usarlo en código bloqueante | `.await().atMost(...)` en un worker o hilo virtual |
| Llamadas en paralelo | `Uni.combine().all().unis(...)` + `.await()` |
| Responder como stream | `@Produces(SERVER_SENT_EVENTS)` + devolver `Multi` |
| Concurrencia limitada | `.onItem().transformToUni(...).merge(n)` |
| Llamar algo bloqueante dentro de un `Uni`/`Multi` | `.runSubscriptionOn(Infrastructure.getDefaultWorkerPool())` |
