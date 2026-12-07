# 7. Hilos: código bloqueante, event loop e hilos virtuales

> Si vienes de Node: aquí se explica por qué en Quarkus escribes `repo.listAll()` **sin `await`**, y qué pasa por debajo.

## 7.1 El problema: esperar a la base de datos

Cuando el código le pide algo a PostgreSQL, la respuesta tarda unos milisegundos. La pregunta es **qué hace el hilo mientras espera**.

**En Node (NestJS):**

```ts
const saludos = await repo.find();
```

Node tiene **un solo hilo** (el *event loop*). Con `await`, ese hilo **no espera**: se va a atender otras peticiones y vuelve cuando llega la respuesta. Por eso en Node todo tiene que ser `async`: si algo bloquea ese único hilo (por ejemplo `fs.readFileSync`), se congela toda la app.

**En Java/Quarkus (lo que tenemos):**

```java
List<Saludo> saludos = saludoRepository.listAll();   // sin await
```

Esto es **bloqueante**: el hilo se queda quieto hasta que PostgreSQL responde. Java lo resuelve teniendo **muchos hilos**: si uno espera, los demás atienden otras peticiones.

## 7.2 ¿Por qué Java no funciona como Node?

Por historia, no porque una forma sea "la correcta":

- **Node (2009)** nació asíncrono porque JavaScript venía del navegador, que tiene un solo hilo. Todo el ecosistema se hizo `async` desde el día uno.
- **Java (1995)** nació con hilos de verdad. La forma natural era **un hilo por petición**. JDBC (1997), la forma estándar de hablar con bases de datos, se diseñó bloqueante, y encima de él se construyó todo: Hibernate, transacciones, Spring y Quarkus.

Java tiene una versión asíncrona (Hibernate Reactive, con `Uni`), pero como **no tiene `async/await`**, se escribe encadenando funciones, como las Promises con `.then()` de antes:

```java
// Reactivo: no bloquea, pero cuesta leerlo
return repo.listAll()
    .onItem().transform(lista -> lista.stream().map(SaludoResponse::desde).toList());

// Bloqueante: lo que usamos
return repo.listAll().stream().map(SaludoResponse::desde).toList();
```

El modelo de Node también tiene costos, aunque uno se acostumbra:

| En Node | En Java con hilos |
|---|---|
| `async` se contagia: si una función usa `await`, todas las que la llaman también deben ser `async` | No existe: todo es código normal |
| Un cálculo pesado congela **toda** la app | Solo ocupa su hilo; los demás siguen |
| El trace id necesita `AsyncLocalStorage` | El MDC funciona fácil: cada petición tiene su hilo (ver `TraceIdFilter`) |
| Usa 1 núcleo (para más: cluster o PM2) | Usa todos los núcleos solo |

## 7.3 Los dos tipos de hilo de Quarkus

| Hilo | Nombre en el log | Cuántos | Para qué |
|---|---|---|---|
| **Event loop** (I/O) | `vert.x-eventloop-thread-N` | Pocos (~2 por núcleo) | Código que **nunca** bloquea, como en Node |
| **Worker** | `executor-thread-N` | Muchos (200 o más por defecto) | Código bloqueante: Hibernate ORM, JDBC, etc. |

**Quarkus decide cuál usar mirando lo que devuelve tu método:**

- Devuelve algo normal (`String`, `List<...>`, un DTO) → asume que bloquea → **worker**. Es nuestro caso.
- Devuelve `Uni<...>` o `Multi<...>` (los tipos reactivos, como una Promise) → **event loop**.

Por eso nuestro código funciona sin hacer nada especial.

> ⚠️ **No mezclar:** si un método devuelve `Uni` (event loop) y dentro llamas a Hibernate ORM (bloqueante), Quarkus da un error como *"You have attempted to perform a blocking operation on an IO thread"*. Es el equivalente a usar `readFileSync` en medio de Node.

## 7.4 Qué implica que sea bloqueante

1. **Cada petición ocupa un hilo mientras espera a la BD.** Si llegan más peticiones que workers, las sobrantes hacen cola.
2. **Cada hilo consume memoria** (del orden de 1 MB). 200 no es problema; 10.000 sí.
3. **El límite real suele ser el pool de conexiones.** Agroal, el pool de Quarkus, abre **20 conexiones** a PostgreSQL por defecto (`quarkus.datasource.jdbc.max-size`). Si llegan 100 consultas a la vez, 80 esperan una conexión libre, **da igual el tipo de hilo**. En NestJS con TypeORM pasa lo mismo.

Para la gran mayoría de las APIs esto **no es un problema**: es el modelo de siempre de Java (Spring Boot funciona igual).

## 7.5 Hilos virtuales: "como Node", pero sin `async`

Desde **Java 21** (la que usamos) existen los **hilos virtuales**: hilos muy livianos que maneja la JVM.

1. Escribes código **bloqueante normal**, igual que siempre.
2. Cuando tu código espera a la BD, la JVM **aparta el hilo virtual**, y el hilo real que estaba debajo **se va a hacer otra cosa**, igual que el event loop con `await`.
3. Cuando llega la respuesta, la JVM retoma tu código donde quedó.

| | Node | Java bloqueante | Java hilos virtuales |
|---|---|---|---|
| El hilo real espera a la BD | No | **Sí** | No |
| Hay que escribir `async` / `Uni` | Sí | No | No |
| Miles de peticiones a la vez | Sí | Limitado (~200) | Sí |

### El dibujo

Imagina que llegan **3 peticiones a la vez** (A, B y C) y cada una consulta la BD.

**Con workers normales** (`SaludoController`): cada petición agarra un hilo real y no lo suelta, ni siquiera mientras espera.

```
              tiempo ──────────────────────────────────────────►

executor-thread-1   [A código][A esperando BD · · · · · · · ·][A código]
executor-thread-2   [B código][B esperando BD · · · · · · · ·][B código]
executor-thread-3   [C código][C esperando BD · · · · · · · ·][C código]

  3 peticiones = 3 hilos reales ocupados.
  La mayor parte del tiempo están quietos esperando (· · ·).
  Si llegan 1.000 peticiones, se necesitan 1.000 hilos reales... y no hay tantos.
```

**Con hilos virtuales** (`SaludoHilosVirtualesController`): cada petición tiene su hilo virtual, que **se baja** del hilo real mientras espera.

```
              tiempo ──────────────────────────────────────────►

ForkJoinPool-1-worker-1   [A][B][C]  ( libre para otras peticiones )  [A][B][C]
(el hilo real o carrier)   │  │  │                                     ▲  ▲  ▲
                           │  │  │   se bajan mientras esperan,        │  │  │
                           ▼  ▼  ▼   y se vuelven a subir al terminar  │  │  │
                          ┌──────────────────────────────────────────────┐
                          │  A, B y C esperando la BD                    │
                          │  (hilos virtuales "estacionados":            │
                          │   ocupan un poco de memoria, NO un hilo real)│
                          └──────────────────────────────────────────────┘

  3 peticiones = 1 hilo real.
  El hilo real nunca se queda quieto: solo corre código.
  Si llegan 1.000 peticiones, siguen bastando unos pocos hilos reales.
```

**Es lo mismo que hace Node** con `await`: el event loop no espera, atiende a otro y vuelve. La diferencia es que Node tiene **un** event loop, mientras que la JVM tiene **un carrier por núcleo** de CPU, y tú no escribes `async`.

### Cómo leer el nombre del hilo en el log

```
VirtualThread[#130,quarkus-virtual-thread-1]/runnable@ForkJoinPool-1-worker-1
└─────┬─────┘ └─┬┘ └──────────┬──────────┘ └──┬───┘ └───────────┬──────────┘
      │         │             │               │                 │
   es virtual   id      nombre que le     está corriendo   el hilo REAL (carrier)
                        puso Quarkus      ahora mismo      sobre el que va montado
                        (uno nuevo por
                         cada petición)
```

> ⚠️ **Dos pools distintos con nombres parecidos:**
> - `executor-thread-N`: los **workers de Quarkus** (~200). Cada uno se queda con su petición hasta el final, incluida la espera.
> - `ForkJoinPool-1-worker-N`: los **carriers de la JVM** (uno por núcleo de CPU). Solo ejecutan código, nunca esperan.
>
> Al volver de la BD, un hilo virtual puede subirse a **otro** carrier (por ejemplo `worker-3`): le da igual cuál, mientras esté libre.

### ¿Cuántos hilos virtuales caben en un hilo real?

- **Corriendo:** como máximo **uno por hilo real**, en cada momento. Con 8 núcleos, hay como mucho 8 hilos virtuales ejecutando código a la vez.
- **Esperando:** todos los que quepan en memoria. Mientras esperan **no pertenecen a ningún hilo real**: quedan estacionados en memoria. Cada uno ocupa muy poco (de cientos de bytes a pocos KB, contra ~1 MB de un hilo real), así que pueden ser **cientos de miles o millones**.

Funciona porque una petición típica pasa casi todo el tiempo **esperando**. El código en sí corre en microsegundos.

Los límites reales están en otro lado:
- **El pool de conexiones** (20 por defecto): si 10.000 hilos virtuales quieren consultar, 20 consultan y el resto espera su turno.
- **El CPU**: si las peticiones **calculan** en vez de esperar, se pelean por los pocos hilos reales, igual que en Node.

### Cómo se usa

Se agrega una anotación al endpoint:

```java
import io.smallrye.common.annotation.RunOnVirtualThread;

@GET
@RunOnVirtualThread
public List<SaludoResponse> listar() {
    ...
}
```

O en la **clase**, y entonces aplica a todos sus endpoints:

```java
@Path("/saludos-virtuales")
@RunOnVirtualThread
public class SaludoHilosVirtualesController { ... }
```

No hace falta instalar nada: viene con Quarkus REST, y solo pide Java 21 o más nuevo.

## 7.6 El experimento (en este proyecto)

Hay **dos controladores con la misma lógica**. Los dos usan los mismos casos de uso; solo cambia el tipo de hilo:

| Controlador | Ruta | Hilo |
|---|---|---|
| [SaludoController.java](../src/main/java/org/acme/controller/SaludoController.java) | `/api/saludos` | Worker (sin anotación) |
| [SaludoHilosVirtualesController.java](../src/main/java/org/acme/controller/SaludoHilosVirtualesController.java) | `/api/saludos-virtuales` | Virtual (`@RunOnVirtualThread` en la clase) |

Cada endpoint escribe en el log el hilo en que corre:

```java
Log.infof("listar corre en: %s", Thread.currentThread());
```

Resultado real, llamando a los dos:

```
[SaludoController]               crear corre en:  Thread[#126,executor-thread-1,5,main]
[SaludoController]               listar corre en: Thread[#126,executor-thread-1,5,main]
[SaludoHilosVirtualesController] crear (virtual) corre en:  VirtualThread[#143,quarkus-virtual-thread-0]/runnable@ForkJoinPool-1-worker-1
[SaludoHilosVirtualesController] listar (virtual) corre en: VirtualThread[#151,quarkus-virtual-thread-1]/runnable@ForkJoinPool-1-worker-1
```

Cómo leerlo:

- `SaludoController` corre en `executor-thread-1`: un **worker** normal (hilo real).
- Cada llamada a `SaludoHilosVirtualesController` corre en un **hilo virtual distinto** (`quarkus-virtual-thread-0`, `-1`)...
- ...pero van **montados sobre el mismo hilo real**: `ForkJoinPool-1-worker-1` (el *carrier*). Con miles de peticiones pasaría igual: miles de hilos virtuales sobre unos pocos hilos reales.
- El trace id (`[7b57a6f8-...]` al principio de cada línea del log) **sigue funcionando** en los hilos virtuales.

Pruébalo tú: arranca `quarkus dev`, haz varios GET a `/api/saludos` y a `/api/saludos-virtuales` y compara en el log. Las respuestas son idénticas; solo cambia el hilo.

## 7.7 Cuidados con los hilos virtuales

- **No hacen más rápida la base de datos.** El pool de 20 conexiones sigue siendo el límite. Los hilos virtuales ayudan cuando hay **muchas peticiones esperando** (BD, otras APIs), no cuando la consulta es lenta.
- **No sirven para cálculos pesados (CPU).** Un hilo virtual calculando sin parar ocupa su hilo real igual que uno normal.
- **`synchronized` en Java 21.** Si un hilo virtual se bloquea dentro de un bloque `synchronized`, queda "pegado" (*pinned*) a su hilo real y pierde la ventaja. Java 24 lo corrigió. En Java 21 no es grave para una app normal, pero conviene saberlo si alguna librería vieja lo usa mucho.
- **No es obligatorio.** Para una API con tráfico normal, el worker de siempre está bien. Los hilos virtuales son una mejora que se activa endpoint por endpoint.

## 7.8 Resumen: ¿qué uso?

| Opción | Cuándo |
|---|---|
| **Bloqueante normal** (sin anotación) | Por defecto. Suficiente para la mayoría de las APIs |
| **`@RunOnVirtualThread`** | Mucha concurrencia esperando I/O (BD, APIs externas). Mismo código, solo una anotación |
| **Reactivo** (`Uni`, Hibernate Reactive) | Casos muy específicos. Obliga a reescribir todo y es más difícil de leer |
