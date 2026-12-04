# Paso 4: Plugins y comandos de Maven

En NestJS los comandos están en `"scripts"` del `package.json`. En Maven **no hay archivo de scripts**: los comandos vienen de los **plugins**.

---

## 1. Plugin vs dependencia

Las dos son archivos `.jar` que Maven descarga a `.m2`. La diferencia es **quién los usa y cuándo**.

| | Dependencia | Plugin |
|---|---|---|
| ¿Quién la usa? | **Tu código** | **Maven** |
| ¿Dónde se escribe en el `pom.xml`? | `<dependencies>` | `<build><plugins>` |
| ¿Se hace `import` en Java? | Sí | No, nunca |
| ¿Va en la app final? | Sí (salvo `scope test`) | No |
| Si la quitas... | Tu código deja de compilar | Tu código compila, pero pierdes comandos |
| Ejemplo en este proyecto | `quarkus-rest` | `quarkus-maven-plugin` |
| Equivalente en Node.js | `@nestjs/core`, `express` | `@nestjs/cli`, `jest`, `typescript` |

### Analogía

Si tu app fuera un **mueble**:
- Las **dependencias** son las piezas (madera, tornillos, bisagras): quedan **dentro** del mueble terminado.
- Los **plugins** son las herramientas (taladro, sierra): las usas para **armarlo**, pero no van dentro del mueble.

---

## 2. Los plugins de este proyecto

Están en la sección `<build><plugins>` del `pom.xml`:

| Plugin | Qué te da |
|--------|-----------|
| `quarkus-maven-plugin` | `quarkus:dev` (arrancar en modo dev), `quarkus:build`, `quarkus:add-extension`, `quarkus:list-extensions`… |
| `maven-compiler-plugin` | Compila tu código Java |
| `maven-surefire-plugin` | Corre las pruebas unitarias (`.\mvnw.cmd test`) |
| `maven-failsafe-plugin` | Corre las pruebas de integración (`.\mvnw.cmd verify`) |

Además hay un **perfil** llamado `native`, que compila la app como un programa nativo que no necesita Java para correr. Es un tema avanzado.

---

## 3. Dos tipos de comandos: fases y goals

### Fases (sin dos puntos)

Son pasos estándar de Maven que funcionan **igual en todos los proyectos Maven del mundo**, sean de Quarkus, Spring o cualquier otro:

```
compile  →  test  →  package  →  verify  →  install
```

Van **en orden**: si pides `package`, Maven primero hace `compile` y `test`.

| Fase | Qué hace |
|------|----------|
| `compile` | Compila el código de `src/main/` |
| `test` | Corre las pruebas unitarias |
| `package` | Arma la app lista para usar (en `target/`) |
| `verify` | Corre las pruebas de integración |
| `install` | Copia tu proyecto a `.m2` para que otros proyectos tuyos lo usen como dependencia |

Cada plugin se "engancha" a una fase. Por ejemplo, `maven-surefire-plugin` se ejecuta en la fase `test`.

### Goals (con dos puntos)

Tienen la forma **`plugin:tarea`** y ejecutan una tarea concreta de un plugin:

```powershell
.\mvnw.cmd quarkus:dev
```
- `quarkus` es el **prefijo** del plugin. Por convención, un plugin llamado `xxx-maven-plugin` se escribe como `xxx`. Entonces `quarkus` = `quarkus-maven-plugin`.
- `dev` es la **tarea** (goal) dentro de ese plugin.

---

## 4. ¿Dónde está definido `quarkus:dev`?

**No está en tu proyecto.** Tu `pom.xml` solo dice "usa este plugin":

```xml
<plugin>
    <groupId>${quarkus.platform.group-id}</groupId>   <!-- io.quarkus.platform -->
    <artifactId>quarkus-maven-plugin</artifactId>
    <version>${quarkus.platform.version}</version>     <!-- 4.0.1 -->
    <extensions>true</extensions>
</plugin>
```

> `${...}` es una **variable**. Su valor está en la sección `<properties>`, al inicio del `pom.xml`.

El código que de verdad arranca la app está **dentro del plugin descargado**:
```
C:\Users\<tu-usuario>\.m2\repository\io\quarkus\platform\quarkus-maven-plugin\4.0.1\quarkus-maven-plugin-4.0.1.jar
```

Ese `.jar` es un programa Java que contiene:
- una lista de sus goals (`dev`, `build`, `add-extension`…);
- el código de cada goal. El de `dev` compila tu código, arranca la app y vigila tus archivos para recargar cuando cambian.

Es como `nest start --watch`: ese comando no está en tu proyecto, está en el paquete `@nestjs/cli` dentro de `node_modules`.

### ¿Y `quarkus dev` (con espacio)?

Es un comando del **Quarkus CLI**. El CLI no arranca la app por sí mismo: llama a `mvnw quarkus:dev` por ti. Las dos formas terminan en el mismo plugin.

### Ver la ayuda de un plugin

```powershell
.\mvnw.cmd quarkus:help                              # todos los goals del plugin
.\mvnw.cmd quarkus:help "-Ddetail" "-Dgoal=dev"      # opciones del goal dev
```

---

## 5. Entonces, ¿todo está estandarizado?

Sí, en dos niveles:

1. **Maven:** las fases (`compile`, `test`, `package`…) son iguales en **cualquier** proyecto Java con Maven. Si las aprendes aquí, te sirven en todas partes.
2. **Cada plugin:** trae sus propios goals. Todo proyecto con `quarkus-maven-plugin` tiene `quarkus:dev`. Un proyecto Spring Boot usa `spring-boot-maven-plugin` y tiene `spring-boot:run`.

**Ventaja:** no escribes scripts y todos los proyectos se manejan igual.
**Desventaja:** no puedes inventar un comando con cualquier nombre tan fácil como en npm.

### Comparación con `package.json`

```
"scripts": {
  "start:dev": "nest start --watch"   →  .\mvnw.cmd quarkus:dev
  "build":     "nest build"           →  .\mvnw.cmd package
  "test":      "jest"                 →  .\mvnw.cmd test
}
```
En npm **tú escribes** los scripts. En Maven **ya vienen** con los plugins, y tú solo eliges cuál ejecutar.
