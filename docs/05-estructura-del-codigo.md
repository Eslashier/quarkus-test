# Paso 5: Estructura del código, el `main` y Jakarta

---

## 1. ¿Dónde está el `main`?

**En un proyecto Quarkus no hay `main`.** Es normal.

Quarkus **genera el `main` automáticamente** al compilar (queda dentro de `target/quarkus-app/`). Ese `main` generado:

1. Arranca el servidor HTTP (por defecto en el puerto 8080).
2. Busca tus clases con **anotaciones** (las palabras con `@`) y las registra solas.

Por ejemplo, `GreetingResource.java` tiene `@Path("/hello")`. Quarkus la encuentra y crea la ruta `GET /hello` **sin que la registres en ningún lado**.

### Comparado con NestJS

| NestJS | Quarkus |
|--------|---------|
| `main.ts` con `NestFactory.create(AppModule)` y `app.listen(3000)` | No existe: Quarkus lo genera |
| `app.module.ts`, donde registras controllers y providers | No existe: Quarkus encuentra las clases por sus anotaciones |
| El puerto se pone en `main.ts` | El puerto se pone en `application.properties` |

### ¿Y si necesito mi propio `main`?

Para una API REST normal **no hace falta**. Pero si quieres ejecutar algo antes de arrancar, o hacer un programa de línea de comandos, puedes crearlo con `@QuarkusMain`:

```java
package org.acme;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

@QuarkusMain
public class Main {
    public static void main(String... args) {
        System.out.println("Arrancando...");
        Quarkus.run(args);   // aquí arranca Quarkus normalmente
    }
}
```

---

## 2. Dónde va cada cosa

```
src/
├── main/
│   ├── java/org/acme/                  ← tu código Java
│   │   └── GreetingResource.java
│   └── resources/
│       └── application.properties      ← configuración
└── test/java/org/acme/                 ← tus pruebas
```

- **`org/acme/`** son carpetas que coinciden con el **paquete** Java (`package org.acme;`). En Java, la carpeta y el paquete **deben** coincidir.
- **`application.properties`** reemplaza casi todo lo que en Nest configurabas en `main.ts` o con `ConfigModule`. Ejemplo:
  ```properties
  quarkus.http.port=8080
  quarkus.http.cors.enabled=true
  ```

---

## 3. Leyendo `GreetingResource.java` línea por línea

```java
package org.acme;                          // 1. en qué paquete (carpeta) está esta clase

import jakarta.ws.rs.GET;                  // 2. importa anotaciones del estándar Jakarta REST
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/hello")                            // 3. esta clase atiende la ruta /hello
public class GreetingResource {

    @GET                                   // 4. este método responde a peticiones GET
    @Produces(MediaType.TEXT_PLAIN)        // 5. responde texto plano (no JSON)
    public String hello() {
        return "Hola mundo";               // 6. lo que ve el navegador
    }
}
```

> En Quarkus, a los "controllers" se les suele llamar **resources** (recursos). Por eso la clase se llama `GreetingResource`.

| NestJS | Quarkus |
|--------|---------|
| `@Controller('hello')` | `@Path("/hello")` |
| `@Get()` | `@GET` |
| `@Post()` | `@POST` |
| `@Param('id')` | `@PathParam("id")` (o `@RestPath`) |
| `@Query('q')` | `@QueryParam("q")` (o `@RestQuery`) |
| `@Injectable()` | `@ApplicationScoped` |

---

## 4. ¿Qué es Jakarta?

Fíjate en los imports: empiezan por **`jakarta.`**, no por `io.quarkus.`. Es decir, esas anotaciones **no son de Quarkus**.

### Jakarta EE = un conjunto de estándares de Java

**Jakarta EE** es un conjunto de **especificaciones** (reglas escritas) que dicen *cómo* deben funcionar las cosas típicas de una aplicación de servidor: endpoints REST, inyección de dependencias, base de datos, validación…

Una especificación es solo el "contrato": nombres de anotaciones, interfaces y qué deben hacer. **No trae el código que lo hace funcionar.** Ese código lo pone un framework, en este caso Quarkus.

Es parecido a una **interface** en TypeScript: define la forma, y otra clase la implementa.

### Las partes de Jakarta que usa este proyecto

| Especificación Jakarta | Paquete | Para qué | Quién la implementa en Quarkus |
|------------------------|---------|----------|--------------------------------|
| **Jakarta REST** (antes JAX-RS) | `jakarta.ws.rs` | Endpoints HTTP: `@Path`, `@GET`… | Extensión `quarkus-rest` |
| **Jakarta CDI** | `jakarta.inject`, `jakarta.enterprise` | Inyección de dependencias: `@Inject`, `@ApplicationScoped` | Extensión `quarkus-arc` |

Otras que vas a ver más adelante:

| Especificación | Paquete | Para qué |
|----------------|---------|----------|
| Jakarta Persistence (JPA) | `jakarta.persistence` | Base de datos: `@Entity`, `@Id`… (como TypeORM) |
| Jakarta Validation | `jakarta.validation` | Validar datos: `@NotNull`, `@Email`… (como `class-validator`) |
| Jakarta JSON Binding | `jakarta.json.bind` | Convertir objetos a JSON y al revés |

### ¿Por qué se llama "Jakarta"? (un poco de historia)

1. Antes se llamaba **Java EE** y era de Oracle. Los imports empezaban por **`javax.`** (por ejemplo `javax.ws.rs.GET`).
2. En 2017 Oracle se lo pasó a la **Fundación Eclipse**, pero no le dejó usar la marca "Java". Por eso lo renombraron **Jakarta EE**.
3. En 2020 los paquetes también cambiaron de `javax.*` a **`jakarta.*`**.

> 💡 Si ves tutoriales viejos con `import javax.ws.rs...`, es lo mismo, pero con el nombre antiguo. En Quarkus 3 y 4 se usa siempre `jakarta.`.

### ¿Por qué importa?

Como es un **estándar**, lo que aprendes sirve fuera de Quarkus. Las mismas anotaciones `@Path` y `@GET` funcionan en otros servidores Java como WildFly, Open Liberty o Payara.

Spring Boot es distinto: para los endpoints usa sus propias anotaciones (`@RestController`, `@GetMapping`), aunque también usa Jakarta para base de datos (`@Entity`) y validación.

---

## 5. Resumen

- **No hay `main`**: Quarkus lo genera y encuentra tus clases por sus anotaciones.
- **No hay `app.module`**: no registras nada a mano.
- La configuración va en **`application.properties`**.
- **`jakarta.*`** = anotaciones **estándar** de Java (las reglas). **Quarkus** = el que las hace funcionar.
