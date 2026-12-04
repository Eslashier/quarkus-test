# Paso 3: Cómo funcionan las dependencias

Una **dependencia** es una librería que **tu código** usa. Por ejemplo, `@Path` y `@GET` en `GreetingResource.java` vienen de la dependencia `quarkus-rest`.

---

## 1. Dónde se escriben: el `pom.xml`

El `pom.xml` es la **lista de lo que necesita el proyecto**, igual que el `package.json`. Las dependencias van dentro de `<dependencies>`:

```xml
<dependencies>
    <dependency>
        <groupId>io.quarkus</groupId>
        <artifactId>quarkus-rest</artifactId>
    </dependency>
    ...
</dependencies>
```

Cada dependencia se identifica con tres datos:

| Dato | Qué es | Ejemplo |
|------|--------|---------|
| `groupId` | Quién la publica (como el `@scope` de npm) | `io.quarkus` |
| `artifactId` | El nombre de la librería | `quarkus-rest` |
| `version` | La versión | `4.0.1` |

---

## 2. Cómo sabe Maven si ya la tienes

Maven **no recuerda** qué "instalaste". Cada vez que compila hace esto con cada dependencia:

1. Con los tres datos arma la ruta de una carpeta, siempre de la misma forma:
   ```
   io.quarkus : quarkus-rest : 4.0.1
        ↓
   C:\Users\<tu-usuario>\.m2\repository\io\quarkus\quarkus-rest\4.0.1\quarkus-rest-4.0.1.jar
   ```
2. Si el archivo **existe**, lo usa.
3. Si **no existe**, lo descarga de internet (Maven Central) y lo guarda en esa ruta.

**"Tener instalada" una dependencia** = está escrita en el `pom.xml` **y** su archivo está en `.m2`.
- Si falta en el `pom.xml`, tu código no la puede usar.
- Si falta en `.m2`, Maven la descarga solo.

> 💡 **Prueba:** para saber si ya tienes todo descargado, compila sin internet (modo *offline*). Si funciona, está todo en `.m2`:
> ```powershell
> .\mvnw.cmd -o compile
> ```

### `.m2` vs `node_modules`

| npm | Maven |
|-----|-------|
| `node_modules/` dentro de **cada** proyecto | `.m2\repository` **una sola vez** en tu usuario |
| Si tienes 10 proyectos, tienes 10 copias | Los 10 proyectos comparten la misma copia |
| Se borra borrando `node_modules` | Se borra borrando `C:\Users\<tu-usuario>\.m2\repository` |

---

## 3. ¿Y la versión? El BOM

En tu `pom.xml`, las dependencias de Quarkus **no dicen versión**. La sacan del **BOM** (*Bill of Materials*, "lista de materiales"), que está más arriba en `<dependencyManagement>`:

```xml
<quarkus.platform.version>4.0.1</quarkus.platform.version>
...
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.quarkus.platform</groupId>
            <artifactId>quarkus-bom</artifactId>
            <version>4.0.1</version>
            ...
```

El BOM es una lista de versiones que **funcionan bien juntas**. Así no escribes la versión de cada librería, y para actualizar Quarkus cambias **un solo número**.

---

## 4. Las dependencias de tus dependencias

`quarkus-rest` a su vez necesita otras librerías (Vert.x, Jackson, etc.), y esas necesitan otras más. Se llaman **dependencias transitivas**, y Maven las descarga solas con el mismo método.

Por eso tu `pom.xml` tiene 4 dependencias, pero se descargan **cientos** de archivos.

Para ver el árbol completo:
```powershell
.\mvnw.cmd dependency:tree
```

---

## 5. Dependencias solo para pruebas (`scope test`)

Algunas dependencias tienen `<scope>test</scope>`:

```xml
<dependency>
    <groupId>io.quarkus</groupId>
    <artifactId>quarkus-junit</artifactId>
    <scope>test</scope>
</dependency>
```

- Solo las puede usar el código de `src/test/`.
- **No** van en la app final.
- Son como las `devDependencies` de npm, por ejemplo `jest` o `@types/jest`.

---

## 6. Agregar una dependencia nueva

En Quarkus, la mayoría de librerías vienen como **extensiones**. Para agregar una:

```powershell
quarkus ext list --installable                  # ver las que puedes agregar
quarkus ext add rest-jackson                     # agregar una (ejemplo: JSON para REST)
```
o con Maven:
```powershell
.\mvnw.cmd quarkus:list-extensions
.\mvnw.cmd quarkus:add-extension "-Dextensions=rest-jackson"
```

Estos comandos **solo escriben la dependencia en el `pom.xml`**. La descarga ocurre la próxima vez que compilas o corres el proyecto.

También puedes escribirla a mano en el `pom.xml`. Funciona igual.

---

Siguiente: ¿qué diferencia hay entre una dependencia y un plugin? → [04-plugins-y-comandos.md](04-plugins-y-comandos.md)
