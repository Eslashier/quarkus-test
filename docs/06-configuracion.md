# Paso 6: Configuración (`application.properties`, `.env` y variables de entorno)

---

## 1. Dónde se configura la app

Casi toda la configuración va en:
```
src/main/resources/application.properties
```

Si el archivo está vacío, Quarkus usa sus valores por defecto. Por ejemplo, el puerto **8080**.

El formato es `nombre.de.la.propiedad=valor`, una por línea. Las líneas que empiezan con `#` son comentarios.

**Así está configurado este proyecto:**
```properties
# Puerto: usa la variable PORT (del .env o del sistema). Si no existe, 8080.
quarkus.http.port=${PORT:8080}

# Prefijo para todos los endpoints REST: /hello pasa a /api/hello
quarkus.rest.path=/api
```
Y en el archivo `.env`, en la raíz del proyecto:
```properties
PORT=7777
```
Resultado: la app arranca en `http://localhost:7777` y el endpoint queda en **`http://localhost:7777/api/hello`**.

---

## 2. ¿Qué va en `application.properties`, qué va en `.env` y qué va como constante?

La pregunta clave es: **¿puede cambiar sin tocar el código?**

| Si el valor... | Va en... | Ejemplo |
|----------------|----------|---------|
| Cambia según dónde corre la app (tu PC, pruebas, producción) | `application.properties` | Puerto, URL de la base de datos, nivel de log |
| Podría ajustarse sin recompilar | `application.properties` | Número de reintentos, tamaño máximo de página |
| Es **secreto** | `.env` o variable de entorno | Contraseñas, API keys, tokens |
| Es parte de la lógica: si cambia, cambia cómo funciona el programa | **Constante** en Java | Nombres de estados, reglas fijas |

```java
// Constantes: lógica fija, viven en el código
public class Pedido {
    public static final int DIAS_PARA_DEVOLUCION = 30;
    public static final String ESTADO_PENDIENTE = "PENDIENTE";
}
```

| NestJS | Quarkus |
|--------|---------|
| `config/` o `ConfigModule` con valores por defecto | `application.properties` |
| `.env` | `.env` (funciona igual, sin instalar nada) |
| `const` / `enum` | `static final` / `enum` |

---

## 3. Las fuentes de configuración y quién gana

Quarkus lee la configuración de **varios lugares a la vez**. Si el mismo valor está en varios, gana el de mayor prioridad:

| Prioridad | Fuente | Ejemplo |
|-----------|--------|---------|
| 1 (gana) | Parámetro `-D` al arrancar | `quarkus dev "-Dquarkus.http.port=9090"` |
| 2 | Variable de entorno del sistema | `$env:QUARKUS_HTTP_PORT = "9090"` |
| 3 | Archivo `.env` en la raíz del proyecto | `QUARKUS_HTTP_PORT=9090` |
| 4 (pierde) | `application.properties` | `quarkus.http.port=9090` |

Es decir, `application.properties` tiene los **valores por defecto**, y lo demás los **sobrescribe** sin tocar el archivo. Así se configura en producción y en Docker.

---

## 4. El archivo `.env`

- Va en la **raíz del proyecto**, al lado del `pom.xml`.
- Formato: `NOMBRE=valor`, sin espacios alrededor del `=` y sin comillas.
- Quarkus lo lee solo (en Node.js tendrías que instalar `dotenv`).
- **No se sube al repositorio**: este proyecto ya lo tiene en el `.gitignore`.
- Si lo cambias, reinicia `quarkus dev` (tecla `q` y vuelve a arrancar).

```properties
PORT=7777
DB_PASSWORD=secreto123
```

---

## 5. La regla del nombre

Para convertir una propiedad en variable de entorno: todo en **MAYÚSCULAS**, y los **puntos y guiones pasan a ser guiones bajos**.

```
quarkus.http.port            →  QUARKUS_HTTP_PORT
quarkus.rest.path            →  QUARKUS_REST_PATH
quarkus.datasource.password  →  QUARKUS_DATASOURCE_PASSWORD
saludo.mensaje               →  SALUDO_MENSAJE
```

---

## 6. ¿Las variables tienen que pasar por `application.properties`?

**No es obligatorio.** Hay dos formas y las dos funcionan:

### Forma 1: directo

Solo en el `.env`, usando el nombre "traducido":
```properties
# .env
QUARKUS_HTTP_PORT=7777
```

### Forma 2: pasando por `application.properties` (la que usa este proyecto)

```properties
# .env
PORT=7777
```
```properties
# application.properties
quarkus.http.port=${PORT:8080}
```
`${PORT:8080}` significa: "usa la variable `PORT` y, si no existe, usa `8080`". Es como `process.env.PORT || 8080` en Node.js.

### ¿Cuál usar?

| | Directo | Por `application.properties` |
|---|---|---|
| Menos código | ✅ | |
| Puedes usar el nombre que quieras (`PORT`, `DB_PASSWORD`) | | ✅ |
| Se ve el valor por defecto | | ✅ |
| Mirando un solo archivo sabes **todo** lo que necesita la app | | ✅ |

**Recomendación:** pásalas por `application.properties`. Así ese archivo es la **lista completa** de lo que tu app necesita, y los secretos se quedan en el `.env`:
```properties
quarkus.datasource.password=${DB_PASSWORD}
```

---

## 7. Perfiles: un valor distinto para cada modo

Quarkus tiene tres modos (perfiles):

| Perfil | Cuándo se activa |
|--------|------------------|
| `dev` | Con `quarkus dev` |
| `test` | Al correr las pruebas |
| `prod` | Al correr la app empaquetada (`java -jar ...`) |

Se escriben con `%perfil.` delante de la propiedad:
```properties
quarkus.http.port=8080          # para todos los modos
%dev.quarkus.http.port=7777     # solo en dev
%test.quarkus.http.port=9091    # solo en pruebas
```

Es como tener `.env.development` y `.env.test` en Node.js, pero en un solo archivo.

> Si no configuras nada para las pruebas, Quarkus usa el puerto **8081**, para no chocar con tu app en modo dev.

---

## 8. Ejemplo: el puerto

Todas estas formas sirven. Elige según el caso:

| Forma | Cómo | Cuándo |
|-------|------|--------|
| `application.properties` | `quarkus.http.port=9090` | Valor fijo del proyecto |
| `.env` + `application.properties` | `PORT=7777` y `quarkus.http.port=${PORT:8080}` | Cada persona o servidor usa su puerto (**lo que tiene este proyecto**) |
| Al arrancar | `quarkus dev "-Dquarkus.http.port=9090"` | Una prueba rápida |
| Variable del sistema | `$env:PORT = "9090"` y luego arrancar | Servidores, Docker |

---

## 9. Ejemplo: el prefijo de la API

Es el equivalente a `app.setGlobalPrefix('api')` de NestJS:
```properties
quarkus.rest.path=/api
```
- `@Path("/hello")` en el código **no cambia**.
- Quarkus le pone `/api` delante: el endpoint queda en `/api/hello`.
- `/hello` sin prefijo devuelve **404**.

### Ojo: hay una propiedad parecida

| Propiedad | Qué cambia |
|-----------|------------|
| `quarkus.rest.path=/api` | **Solo tus endpoints REST** → `/api/hello`. La Dev UI sigue en `/q/dev-ui`. ✅ Usa esta para un prefijo de API. |
| `quarkus.http.root-path=/api` | **Todo** lo que sirve la app, incluida la Dev UI → `/api/q/dev-ui`. Sirve cuando toda la app vive bajo una ruta (por ejemplo, detrás de un proxy). |

---

## 10. Tu propia configuración en el código

Puedes inventar tus propias propiedades:
```properties
# application.properties
saludo.mensaje=${SALUDO_MENSAJE:Hola mundo}
```

Y leerlas en Java con `@ConfigProperty`:
```java
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Path("/hello")
public class GreetingResource {

    @ConfigProperty(name = "saludo.mensaje")
    String mensaje;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return mensaje;
    }
}
```

- Quarkus **inyecta** el valor en el campo `mensaje`. En NestJS harías `configService.get('SALUDO_MENSAJE')`.
- Si la propiedad no existe en ningún lado, **la app no arranca** y te dice cuál falta. Para que sea opcional: `@ConfigProperty(name = "saludo.mensaje", defaultValue = "Hola")`.

### Variables obligatorias y con reglas (lo más parecido a Joi)

Quarkus **no tiene un Joi**: un esquema central con todas las variables. Lo más cercano es `@ConfigMapping` con anotaciones de validación. El ejemplo real de este proyecto, con `POKEAPI_URL` y `POKEAPI_TIMEOUT_MS`, está en el [doc 08, sección 8.3](08-api-externa.md#83-variables-obligatorias-y-validadas-el-joi-de-quarkus). Resumen:

- **Obligatoria** = sin `:defecto` en `application.properties` (`${POKEAPI_URL}`).
- **Con reglas** = `@URL`, `@Min`, `@Max` sobre un `@ConfigMapping`.
- **Ojo:** solo se valida al arrancar si **alguien la lee al arrancar**. Hay cosas que leen su configuración recién al primer uso, como el REST Client.

---

## 11. Resumen

- `application.properties` = configuración y valores por defecto (**se sube** al repositorio).
- `.env` = valores locales y secretos (**no se sube**).
- Variables de entorno y `-D` = sobrescriben todo, sin tocar archivos.
- Nombre de variable = propiedad en MAYÚSCULAS con `_` en vez de `.`.
- `${VARIABLE:defecto}` = usar una variable con un valor de respaldo.
- `${VARIABLE}` (sin `:defecto`) = obligatoria; con `@ConfigMapping` + `@URL`/`@Min`/`@Max` se validan reglas (doc 08).
- `%dev.` / `%test.` / `%prod.` = valor distinto para cada modo.
