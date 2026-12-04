# Paso 2: Arrancar el proyecto

> Antes: tener Java, mise y Quarkus listos ([01-crear-proyecto.md](01-crear-proyecto.md)).

Todos los comandos se escriben en la terminal, **dentro de la carpeta del proyecto** (por ejemplo `hola-quarkus`).

---

## 1. Descargar las dependencias (opcional)

En Maven **no hay un `npm install`**. Las librerías se descargan solas la primera vez que compilas o corres el proyecto.

Si quieres ver la descarga por separado, compila:

```powershell
.\mvnw.cmd compile
```

- Vas a ver muchas líneas `Downloading from central: ...`. Cada una es una librería que se está descargando.
- Al final debe decir **`BUILD SUCCESS`**.
- La próxima vez ya no descarga nada: queda guardado en `C:\Users\<tu-usuario>\.m2\repository`.

¿Cómo sabe Maven qué descargar? → [03-dependencias.md](03-dependencias.md)

---

## 2. Arrancar en modo desarrollo

Puedes usar cualquiera de estas tres formas. Las tres hacen **lo mismo**:

```powershell
quarkus dev                # con el Quarkus CLI
.\mvnw.cmd quarkus:dev     # con el Maven que trae el proyecto (recomendado)
mvn quarkus:dev            # con el Maven instalado con mise
```

¿Por qué hacen lo mismo?
- `quarkus dev` (el CLI) por dentro llama a Maven con `quarkus:dev`.
- `mvnw` y `mvn` son los dos Maven. La diferencia es que `mvnw` usa la versión exacta que pide el proyecto y le funciona a cualquiera que lo descargue, aunque no tenga Maven instalado.

### Qué vas a ver

1. (Solo la primera vez) las descargas de librerías.
2. El logo de Quarkus y esta línea:
   ```
   Listening on: http://localhost:7777
   ```
3. Abre http://localhost:7777/api/hello en el navegador. Debe aparecer el saludo de `GreetingResource.java`.

> Por defecto Quarkus usa el puerto **8080** y no pone prefijo (`http://localhost:8080/hello`). En este proyecto cambiamos el puerto a **7777** y agregamos el prefijo **`/api`**. Ver [06-configuracion.md](06-configuracion.md).

### Recarga automática (Live Coding)

Quarkus tiene *hot reload*, que aquí se llama **Live Coding**. Viene activado en modo dev; en el log aparece `Live Coding activated`.

**Pruébalo:**
1. Abre `src/main/java/org/acme/GreetingResource.java`.
2. Cambia el texto que devuelve el método y guarda.
3. Recarga el navegador. El cambio aparece **sin reiniciar nada**.

**Cómo funciona:** Quarkus **no** recompila al guardar. Recompila cuando llega la **siguiente petición** (al recargar el navegador o llamar desde Postman). En ese momento detecta qué cambió, recompila y reinicia, normalmente en menos de un segundo.

| NestJS `--watch` | Quarkus Live Coding |
|------------------|---------------------|
| Reinicia **al guardar** | Reinicia **con la siguiente petición** |
| Si guardas 5 veces, reinicia 5 veces | Reinicia una sola vez, cuando vuelves a probar |

**Qué se recarga solo:**
- ✅ Código Java (`.java`)
- ✅ `application.properties`
- ✅ Archivos estáticos (HTML, CSS en `src/main/resources/META-INF/resources/`)
- ⚠️ `pom.xml` (por ejemplo, una extensión nueva): debería reiniciar solo; si algo raro pasa, reinicia a mano.
- ⚠️ `.env`: mejor reinicia a mano (`q` y volver a arrancar).

**Si tu código tiene un error**, el navegador muestra una página con el error y la línea exacta. Lo corriges, guardas, recargas y sigue funcionando.

---

### Teclas mientras corre (la consola de dev)

Al arrancar, en la parte de abajo de la terminal aparece algo como esto:

```
--
Tests paused
Press [e] to edit command line args (currently ''), [r] to resume testing, [o] Toggle test output, [:] for the terminal, [h] for more options>
```

Es un menú: pulsas **una sola tecla** (sin Enter) y Quarkus hace algo. Traducido:

- **Tests paused**: las pruebas automáticas están en pausa (no se están ejecutando).
- **[e] to edit command line args**: cambiar los parámetros con los que arrancó la app.
- **[r] to resume testing**: activar las pruebas automáticas.
- **[o] Toggle test output**: mostrar u ocultar lo que imprimen las pruebas.
- **[:] for the terminal**: entrar a una mini terminal de Quarkus.
- **[h] for more options**: ver el menú completo.

#### Todas las teclas

> La lista exacta puede variar un poco según la versión de Quarkus. Pulsa **`h`** para ver la de la tuya.

**Generales**

| Tecla | Qué hace | Cuándo usarla |
|-------|----------|---------------|
| `h` | Muestra el menú completo de teclas | Cuando no recuerdas una |
| `q` | **Detiene la app** y sale | Para terminar (como `Ctrl+C`) |
| `s` | **Fuerza un reinicio** ahora | Cuando cambiaste algo que no se recargó solo (por ejemplo el `.env`) |
| `e` | Edita los parámetros de arranque y reinicia | Para probar algo como `-Dquarkus.http.port=9090` sin detener la app |
| `j` | Cambia el nivel de los logs (INFO ↔ DEBUG) | Para ver más detalle de lo que pasa por dentro |
| `:` | Entra al **modo terminal** de Quarkus | Para escribir comandos (ver más abajo) |

**Navegador**

| Tecla | Qué hace |
|-------|----------|
| `w` | Abre tu app en el navegador |
| `d` | Abre la **Dev UI**: un panel web para ver tus endpoints, extensiones, configuración, logs y más |

**Pruebas continuas** (*continuous testing*)

Si activas las pruebas con `r`, Quarkus corre tus tests **solo**, cada vez que cambias código, y te dice en la terminal si pasan o fallan. Es como `jest --watch`.

| Tecla | Qué hace |
|-------|----------|
| `r` | Activa las pruebas. Si ya están activas, **las corre todas otra vez** |
| `p` | **Pausa** las pruebas (vuelven a "Tests paused") |
| `f` | Corre otra vez **solo las que fallaron** |
| `b` | Modo "solo rotas": corre únicamente las pruebas que están fallando |
| `v` | Muestra el detalle de las pruebas que fallaron |
| `o` | Muestra u oculta lo que imprimen las pruebas en la terminal |

> Las pruebas corren en el puerto **8081** (o el que configures con `%test.quarkus.http.port`), así que no chocan con tu app.

**Otras**

| Tecla | Qué hace |
|-------|----------|
| `x` | Abre en tu editor el archivo de la **última excepción** (el último error) |
| `c` | Muestra los contenedores de **Dev Services** (bases de datos que Quarkus levanta sola con Docker; tema más avanzado) |

#### El modo terminal (`:`)

Al pulsar `:` aparece un prompt donde puedes **escribir comandos** y pulsar Enter:

- `help`: lista los comandos disponibles.
- Para volver al menú de teclas, pulsa `Esc` o escribe `exit`.

Al principio casi no lo vas a necesitar. Con las teclas de arriba es suficiente.

#### Las que más vas a usar

1. **`q`**: salir.
2. **`s`**: reiniciar cuando algo no se actualizó.
3. **`d`**: abrir la Dev UI.
4. **`r`**: activar las pruebas automáticas cuando empieces a escribir tests.

---

## 3. Arrancar como en producción

El modo dev es solo para programar. Para correr la app "de verdad" (como `npm run build` + `node dist/main.js`):

```powershell
.\mvnw.cmd package
java -jar target\quarkus-app\quarkus-run.jar
```

- `package` compila, corre las pruebas y deja la app lista en `target\quarkus-app\`.
- `java -jar ...` la arranca. Aquí no hay recarga automática.

---

## 4. Si algo falla

| Error | Solución |
|-------|----------|
| `The JAVA_HOME environment variable is not defined correctly` | Ejecuta `Remove-Item Env:JAVA_HOME` y vuelve a intentar |
| `quarkus` / `mise` / `mvn` *no se reconoce...* | Recarga el PATH: `Update-Env` o ver el paso 2.1 de [01-crear-proyecto.md](01-crear-proyecto.md) |
| `Port 7777 already in use` (o el puerto que uses) | Otra app usa ese puerto (quizás otra copia de este proyecto). Ciérrala o cambia `PORT` en el `.env` |
