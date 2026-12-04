# Paso 1: Preparar tu computador y crear un proyecto Quarkus

Esta guía va desde cero. Si algo falla, busca el error en la sección **"Problemas comunes"** al final.

---

## 0. Palabras que vas a ver mucho

| Palabra | Qué significa |
|---------|---------------|
| **Java / JDK** | El lenguaje y el kit que necesitas para ejecutar y compilar programas Java. Usamos la versión **21**. |
| **Maven** | La herramienta que descarga las librerías de tu proyecto y lo compila. Es como `npm` en Node.js. |
| **`pom.xml`** | El archivo de configuración de Maven. Es como el `package.json`. |
| **`mvnw`** | *Maven Wrapper*: un Maven que viene dentro del proyecto. Así no necesitas tener Maven instalado para trabajar en él. |
| **Quarkus** | El framework para hacer APIs y aplicaciones en Java. Es como NestJS. |
| **Quarkus CLI** | El comando `quarkus` que se escribe en la terminal. Es como el comando `nest`. |
| **mise** | Un programa que instala y cambia versiones de herramientas (Java, Maven, Quarkus...). Es como `nvm`, pero sirve para muchos lenguajes. |
| **PATH** | La lista de carpetas donde Windows busca los programas cuando escribes un comando. Si un programa no está en esa lista, Windows dice *"no se reconoce como nombre de un cmdlet"*. |
| **Extensión** | Un módulo de Quarkus que agrega una función (por ejemplo `rest` para hacer endpoints HTTP). Es como instalar un paquete `@nestjs/...`. |

---

## 1. Comprobar que tienes todo

Abre una terminal (en VS Code: menú **Terminal → New Terminal**) y escribe estos comandos uno por uno:

```powershell
mise --version      # debe mostrar algo como: 2026.12.0 windows-x64
java -version       # debe decir: openjdk version "21..."
mvn -v              # debe decir: Apache Maven 3.10...
quarkus --version   # debe mostrar un número, por ejemplo: 3.40.2
```

- ✅ Si todos muestran un número, salta al **paso 4**.
- ❌ Si alguno dice *"no se reconoce como nombre de un cmdlet"*, sigue con el **paso 2**.

---

## 2. Si la terminal no encuentra los comandos

Casi siempre el programa sí está instalado, pero la terminal tiene una **copia vieja** del PATH.

### 2.1 Recargar el PATH en la terminal que tienes abierta

Copia y pega esto en la terminal:

```powershell
$env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')
```

Luego vuelve a probar `mise --version`.

> Esto solo arregla **esa** terminal. Para arreglarlo en todas, cierra **todas** las ventanas de VS Code y ábrelo de nuevo. Si aun así no funciona, cierra sesión en Windows y vuelve a entrar.

### 2.2 (Opcional) Crear un atajo `Update-Env`

Para no tener que copiar ese comando largo cada vez:

1. En la terminal escribe `notepad $PROFILE`. Si te pregunta si quieres crear el archivo, di **Sí**.
2. Pega esto y guarda:
   ```powershell
   function Update-Env {
       $env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')
   }
   ```
3. Abre una terminal nueva. Desde ahora basta con escribir `Update-Env`.

Si al abrir la terminal sale *"la ejecución de scripts está deshabilitada"*, ejecuta esto una sola vez:
```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```

### 2.3 Si de verdad mise no está en el PATH

Esto se hace **una sola vez**. Agrega las carpetas de mise al PATH de tu usuario:

```powershell
$mise  = "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\jdx.mise_Microsoft.Winget.Source_8wekyb3d8bbwe\mise\bin"
$shims = "$env:LOCALAPPDATA\mise\shims"
$path  = [Environment]::GetEnvironmentVariable("Path", "User")
[Environment]::SetEnvironmentVariable("Path", "$path;$mise;$shims", "User")
```

Después cierra y abre VS Code.

> **¿Qué son los *shims*?** Son pequeños programas con el mismo nombre que la herramienta real (`java.exe`, `mvn.exe`, `quarkus.exe`...). Cuando escribes `java`, el shim le pregunta a mise qué versión usar y la ejecuta.

---

## 3. Instalar el Quarkus CLI

Con mise (lo recomendado, porque ya lo usas para Java y Maven):

```powershell
mise use -g quarkus
```

- `use` significa "instala y activa esta herramienta".
- `-g` significa "para todo mi usuario", no solo para esta carpeta.

Comprueba que quedó instalado:
```powershell
quarkus --version
```

> Otras formas de instalarlo (solo si no usas mise): `choco install quarkus`, `scoop install quarkus-cli` o con JBang. Necesitan tener instalado Chocolatey, Scoop o JBang primero.

---

## 4. Ver las versiones

| Quiero saber... | Comando |
|-----------------|---------|
| La versión del Quarkus CLI | `quarkus --version` |
| La versión de Java | `java -version` |
| La versión de Maven | `mvn -v` |
| Todo lo que instalé con mise | `mise ls` |
| Lo que está activo en esta carpeta | `mise current` |
| Qué versiones de una herramienta puedo instalar | `mise ls-remote quarkus` |

### ⚠️ Versión del CLI ≠ versión del proyecto

Hay **dos** versiones de Quarkus distintas, y es normal que no coincidan:

1. **La del CLI** (`quarkus --version`): es solo la herramienta para crear y manejar proyectos. Por ejemplo: `3.40.2`.
2. **La del proyecto**: es la que de verdad usa tu aplicación. Está en el `pom.xml`, en esta línea:
   ```xml
   <quarkus.platform.version>4.0.1</quarkus.platform.version>
   ```

Cuando corres el proyecto, **manda la del `pom.xml`**. Para cambiar la versión de Quarkus de un proyecto, cambias ese número.

---

## 5. Crear un proyecto nuevo

Primero ve a la carpeta donde quieres guardar tus proyectos. Por ejemplo:
```powershell
cd E:\Codigo\quarkus
```

### Opción A: con el Quarkus CLI (la más fácil)

```powershell
quarkus create app org.acme:mi-app --extension=rest
```

Qué significa cada parte:
- `quarkus create app`: "crea una aplicación nueva".
- `org.acme`: el **groupId**. Es como un "apellido" para tus proyectos y se usa como nombre del paquete Java. Normalmente es un dominio al revés: `com.miempresa`, `co.andres`, etc.
- `mi-app`: el **artifactId**, el nombre del proyecto. También es el nombre de la carpeta que se crea.
- `--extension=rest`: agrega desde el inicio la extensión para hacer endpoints HTTP.

### Opción B: con Maven

Sirve si no tienes el CLI, o si quieres **elegir exactamente** la versión de Quarkus (aquí `4.0.1`):

```powershell
mvn io.quarkus.platform:quarkus-maven-plugin:4.0.1:create `
  "-DprojectGroupId=org.acme" `
  "-DprojectArtifactId=mi-app" `
  "-Dextensions=rest"
```

- La comilla invertida `` ` `` al final de cada línea le dice a PowerShell que el comando sigue en la siguiente línea.
- Los `-D...` van entre comillas porque PowerShell se confunde con los puntos.

### Opción C: desde la página web

1. Entra a https://code.quarkus.io
2. Escribe el Group (`org.acme`) y el Artifact (`mi-app`).
3. Marca la extensión **REST**.
4. Pulsa **Generate your application**, descarga el `.zip` y descomprímelo.

### Después de crearlo

Entra a la carpeta y revisa la versión de Quarkus que te puso:
```powershell
cd mi-app
Select-String -Path pom.xml -Pattern "quarkus.platform.version"
```

---

## 6. Qué archivos se crean

```
mi-app/
├── pom.xml                  ← dependencias y configuración (como package.json)
├── mvnw, mvnw.cmd           ← Maven Wrapper (mvnw.cmd es el de Windows)
├── .mvn/                    ← configuración del wrapper
└── src/
    ├── main/
    │   ├── java/org/acme/
    │   │   └── GreetingResource.java   ← un endpoint de ejemplo: GET /hello
    │   └── resources/
    │       └── application.properties  ← configuración (puerto, base de datos, etc.)
    └── test/java/org/acme/             ← pruebas automáticas
```

---

## 7. Correr el proyecto

```powershell
quarkus dev
```

Los detalles (qué vas a ver, la recarga automática, el modo producción) están en el siguiente documento: [02-arrancar-el-proyecto.md](02-arrancar-el-proyecto.md).

---

## 8. Problemas comunes

### ❌ `mise : El término 'mise' no se reconoce...` (o `java`, `mvn`, `quarkus`)
La terminal tiene un PATH viejo. Ve al **paso 2.1**.

### ❌ `The JAVA_HOME environment variable is not defined correctly`
`JAVA_HOME` apunta a una carpeta de Java que ya no existe. Mira a dónde apunta:
```powershell
$env:JAVA_HOME
```
Solución rápida para esta terminal (borra la variable, y así `mvnw` usa el Java de mise):
```powershell
Remove-Item Env:JAVA_HOME
```
Si sigue apareciendo en terminales nuevas, reinicia VS Code.

### ❌ El proyecto nuevo salió con una versión de Quarkus que no quiero
Abre `pom.xml`, cambia el número en `<quarkus.platform.version>` y guarda. O crea el proyecto con la **opción B** (Maven), que fija la versión.

### ❌ Algunos archivos de `.m2` no se pueden borrar ("está siendo utilizado en otro proceso")
La extensión de Java de VS Code los tiene abiertos. Cierra VS Code y vuelve a intentarlo.

---

## 9. Si vienes de NestJS / npm

| NestJS / npm | Quarkus / Maven |
|--------------|-----------------|
| `nest new app` | `quarkus create app org.acme:app` |
| `package.json` | `pom.xml` |
| `node_modules/` (una por proyecto) | `~/.m2/repository` (una sola, compartida por todos los proyectos) |
| `npm install` | Se hace solo al compilar o correr |
| `npm run start:dev` | `quarkus dev` o `.\mvnw.cmd quarkus:dev` |
| `npm install @nestjs/xyz` | `quarkus ext add xyz` o `.\mvnw.cmd quarkus:add-extension "-Dextensions=xyz"` |
| Ver paquetes disponibles | `quarkus ext list --installable` o `.\mvnw.cmd quarkus:list-extensions` |
| `npm test` | `.\mvnw.cmd test` |
| `npm run build` | `.\mvnw.cmd package` (deja el resultado en `target/quarkus-app/`) |
| `dist/` | `target/` |
| `nvm use 20` | `mise use java@21` |
