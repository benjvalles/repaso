# Mates

Aplicación multiplataforma (escritorio + Android) para que niños de primaria repasen matemáticas mediante sesiones cortas, explicaciones motivadoras y seguimiento de progreso. Pensada para uso doméstico y profesional. Construida con Tauri 2, Svelte 5, TypeScript, Rust y SQLite.

## Características

- Sesiones de preguntas adaptadas al curso (1o a 6o de primaria)
- Evaluación automática de respuestas numéricas
- Explicaciones y reformulaciones generadas por IA
- Tres proveedores LLM intercambiables: Ollama (local/offline), Gemini (cloud) y OpenAI-compatible (LM Studio, OpenRouter, etc.)
- Zona adulta protegida por PIN con gestión de perfiles, dashboard, estadísticas y exportación de datos
- Capa profesional con estudiantes, tutores, grupos, tareas y reportes
- Sincronización cloud opcional mediante Baserow (bidireccional, last-writer-wins)
- Control parental en Android: límite diario, bloqueo de apps y tiempo extra respondiendo preguntas
- Privacidad: nunca se envían datos personales del niño al LLM, solo contexto pedagógico
- Soporte multilingüe: español, catalán, euskera, gallego e inglés (según locale del dispositivo)
- Nivel automático (nunca retrocede) o manual con contexto pedagógico personalizado
- Interfaz en español (detecta el locale del dispositivo)

## Stack tecnológico

| Capa | Tecnología |
|------|------------|
| Frontend | Svelte 5 + TypeScript + Vite |
| Backend | Rust + SQLite (rusqlite) |
| Desktop | Tauri 2 (Linux, Windows, macOS) |
| Móvil | Tauri 2 Android (APK aarch64) |
| IA | Ollama / Gemini / OpenAI-compatible |
| Cloud | Baserow (REST API) + Brevo (email) |

## Requisitos previos

- **Node.js** v22.23.1 o superior
- **pnpm** 9.15.4 (gestor de paquetes)
- **Rust** (via [rustup](https://rustup.rs))
- Dependencias de sistema para Tauri (consulta [tauri.app/start/prerequisites](https://v2.tauri.app/start/prerequisites/))

## Instalación y arranque

```bash
git clone <repo-url>
cd mates
pnpm install
pnpm tauri dev
```

Esto arranca el servidor de desarrollo de Vite (puerto 1420) y la ventana de Tauri.

## Compilación

Para compilar un binario de producción:

```bash
pnpm tauri build
```

Para Android (APK):

```bash
pnpm android:init          # solo la primera vez
pnpm android:build         # build APK aarch64
pnpm android:build:all     # build para todas las targets
```

> **Importante:** Los APK de debug (`pnpm android:dev`) no incluyen el frontend: cargan la web desde el servidor Vite del PC por red local. Si instalas ese APK en el móvil y el servidor no está corriendo (o no estás en la misma red), verás un error de conexión tipo "no se puede conectar a 192.168.x.x:1420". Para probar en el móvil de forma independiente usa `pnpm android:build`.

> **Seguridad:** La configuración de `bundle.resources` incluye el archivo `.env`, por lo que cualquier secreto que contenga (tokens de Baserow, Brevo, etc.) queda embebido dentro del APK generado y es extraíble por cualquiera que tenga el archivo. No distribuyas APKs generados con un `.env` con claves reales.

> **Nota:** El proyecto está en fase de desarrollo. No hay instalador empaquetado; los builds producen binarios funcionales para desarrollo y pruebas.

### Descargas pre-compiladas

Los binarios para todas las plataformas (Linux, Windows, macOS y Android) están disponibles en [GitHub Releases](https://github.com/benjvalles/repaso/releases). Cada release incluye:

- **Linux**: `.deb`, `.AppImage`
- **Windows**: `.msi`, `.exe` (NSIS)
- **macOS**: `.dmg`, `.app`
- **Android**: `.apk` (aarch64)

## Firma del APK (Android)

El build release se firma automáticamente si existen las variables de entorno de firma. Están definidas en `android-signing.env` (raíz del proyecto, gitignored):

```bash
export MATES_ANDROID_KEYSTORE=<ubicación del archivo keystore>
export MATES_ANDROID_KEYSTORE_PASSWORD=<password>
export MATES_ANDROID_KEY_ALIAS=<Alias>
export MATES_ANDROID_KEY_PASSWORD=<password>
```

Para generar el APK firmado:

```bash
pnpm android:build:signed
```

Este script carga `android-signing.env` y ejecuta `tauri android build --target aarch64 --apk`. El APK resultante queda en:

```
src-tauri/gen/android/app/build/outputs/apk/universal/release/app-universal-release.apk
```

Para instalarlo en un dispositivo conectado por USB (con depuración USB activada):

```bash
adb install -r src-tauri/gen/android/app/build/outputs/apk/universal/release/app-universal-release.apk
```

La configuración de firma vive en `src-tauri/gen/android/app/build.gradle.kts` (bloque `signingConfigs`), que lee las variables anteriores con un guard: si no están exportadas, el build release genera un APK sin firmar (`app-universal-release-unsigned.apk`). Si algún día se regenera `gen/android` (borrar carpeta + `pnpm android:init`), hay que volver a añadir ese bloque.

Puedes verificar la firma de un APK con:

```bash
apksigner verify --print-certs <ruta-del-apk>
```

## Instalación en Android con adb

Para instalar el APK en un dispositivo o emulador Android se usa `adb` (Android Debug Bridge), incluido en las **Android SDK Platform Tools**.

### 1. Instalar las Platform Tools

- **Linux (Debian/Ubuntu)**:
  ```bash
  sudo apt install android-tools-adb
  ```
- **macOS** (Homebrew):
  ```bash
  brew install --cask android-platform-tools
  ```
- **Windows**: descarga las Platform Tools desde [developer.android.com/studio/releases/platform-tools](https://developer.android.com/studio/releases/platform-tools), extrae el ZIP y añade la carpeta al `PATH`.

Comprueba la instalación:

```bash
adb version
```

### 2. Activar la depuración USB en el dispositivo

1. En el móvil, ve a **Ajustes → Acerca del teléfono** y pulsa 7 veces sobre "Número de compilación" para activar las opciones de desarrollador.
2. Vuelve a **Ajustes → Sistema → Opciones para desarrolladores** y activa **Depuración USB**.
3. Conecta el móvil al PC por USB. Acepta el diálogo "¿Permitir depuración USB?" en la pantalla del móvil (marca "Permitir siempre desde este equipo" para no repetirlo).

### 3. Verificar la conexión

```bash
adb devices
```

Debe listar el dispositivo con estado `device`. Si aparece `unauthorized`, revisa el diálogo en el móvil. Si no aparece nada, prueba otro cable/puerto o instala los drivers USB del fabricante (en Windows).

### 4. Instalar el APK

**APK compilado localmente (release firmado):**

```bash
adb install -r src-tauri/gen/android/app/build/outputs/apk/universal/release/app-universal-release.apk
```

**APK descargado de GitHub Releases:**

```bash
adb install -r ~/Descargas/mates_*.apk
```

La opción `-r` reinstala/actualiza la app conservando los datos existentes. Sin `-r`, adb falla si la app ya está instalada.

Para instalar en un dispositivo concreto cuando hay varios conectados:

```bash
adb -s <serial> install -r <ruta-del-apk>
```

El `<serial>` es el identificador que muestra `adb devices`.

### 5. Desinstalar / reinstalar limpio

Desinstalar la app (borra todos los datos locales):

```bash
adb uninstall es.benjamin.mates
```

Reinstalar desde cero:

```bash
adb uninstall es.benjamin.mates
adb install <ruta-del-apk>
```

### 6. Comandos útiles

- Ver logs de la app en tiempo real:
  ```bash
  adb logcat -s "Mates" "*:E"
  ```
- Copiar un archivo al dispositivo:
  ```bash
  adb push <archivo-local> /sdcard/Download/
  ```
- Extraer un archivo del dispositivo:
  ```bash
  adb pull /sdcard/Download/<archivo> .
  ```
- Reiniciar el servidor adb si hay problemas de conexión:
  ```bash
  adb kill-server && adb start-server
  ```

### Notas

- El package name de la app es `es.benjamin.mates`.
- El APK de debug (`pnpm android:dev`) carga el frontend desde el servidor Vite del PC por red local; al instalarlo en el móvil sin servidor corriendo verás un error de conexión. Para uso independiente usa `pnpm android:build`.
- En Android 11+ puede ser necesario activar "Instalar apps desconocidas" para el navegador/gestor de archivos si instalas el APK manualmente sin adb.

## Configuración de API keys

La app necesita varias claves según las funcionalidades que quieras usar. Ninguna es obligatoria para el funcionamiento básico con Ollama local.

### Proveedores LLM

Se configuran desde la **zona adulta → pestaña "IA / LLM"** y se guardan en SQLite. No usan el archivo `.env`.

#### Ollama (local/offline, sin API key)

Recomendado para empezar. No necesita internet ni claves.

1. Descarga e instala Ollama desde [ollama.com](https://ollama.com)
2. Instala un modelo: `ollama pull llama3` (o `llama3.2`, `phi4`, etc.)
3. En la app, configura:
   - **URL**: `http://localhost:11434`
   - **Modelo**: `llama3` (o el que hayas instalado)

#### Gemini (cloud)

Calidad alta, necesita conexión a internet.

1. Obtén una API key gratuita en [Google AI Studio](https://aistudio.google.com/apikey)
2. En la app, configura:
   - **Proveedor**: Gemini
   - **API key**: la clave de AI Studio
   - **Modelo**: `gemini-1.5-flash` (recomendado) o `gemini-2.0-flash`

#### OpenAI-compatible

Funciona con cualquier endpoint compatible con la API de OpenAI: LM Studio, OpenRouter, vLLM, llama.cpp server, etc.

- Si usas un servidor local (LM Studio, llama.cpp), no necesitas API key
- Si usas OpenRouter u otro servicio cloud, necesitas su API key

En la app, configura:
- **URL**: la de tu servidor (ej. `http://localhost:1234` para LM Studio)
- **API key**: la del servicio (opcional para local)
- **Modelo**: el nombre del modelo

### Sincronización cloud (Baserow)

La sincronización entre dispositivos usa [Baserow](https://baserow.io), una base de datos online de código abierto. Es **opcional**; sin ella la app funciona completamente local.

Las credenciales de Baserow y Brevo no viven en la app: un proxy de Cloudflare Worker (directorio `proxy/`) las inyecta en las peticiones. Consulta `proxy/README.md` para configurar los secrets (`BASEROW_API_TOKEN`, `BREVO_API_KEY` con `wrangler secret put`) y desplegar el worker.

La sincronización es siempre bidireccional (last-writer-wins): cada operación sube primero los datos locales más recientes y luego descarga los remotos, comparando `updated_at` en formato RFC3339. Para sesiones activas (no borradas), gana siempre la versión local.

### Email transaccional (Brevo)

Brevo se usa para verificación de email y recuperación de contraseña en la capa de sincronización cloud. Su API key se configura como secret del proxy (`wrangler secret put BREVO_API_KEY`); no se necesita ninguna configuración local.

## Uso general

### Zona infantil

1. Al arrancar, el niño selecciona su perfil
2. Inicia una sesión de 10 preguntas
3. Responde cada pregunta; la app evalúa la respuesta y da feedback inmediato
4. Si falla, recibe una explicación motivadora y una reformulación del concepto
5. Al finalizar, ve un resumen con aciertos, precisión y tiempo

### Zona adulta

Acceso protegido por PIN de 4 a 6 dígitos (se define en el primer arranque y se almacena con hash Argon2). Para resetear el PIN se borran todos los datos locales escribiendo `RESET` como confirmación. Contiene:

- **Perfiles**: crear, editar, eliminar y recuperar perfiles infantiles. Cada perfil tiene nombre, curso (1o-6o), edad opcional (6-12 años), nivel automático (nunca retrocede) o manual con contexto pedagógico personalizado (máx. 1000 caracteres)
- **IA / LLM**: configurar proveedor, modelo, URL y API key; probar la conexión
- **Historial**: sesiones realizadas por cada perfil
- **Dashboard**: estadísticas globales, análisis de conceptos (dominados/en progreso/necesitan práctica), evolución por sesión (gráfico de barras), exportación CSV y JSON
- **Profesional**: gestión de estudiantes, tutores, grupos, tareas y reportes
- **Nube**: registro, inicio de sesión, sincronización manual, auto-login al iniciar
- **Control parental (solo Android)**: límite diario de uso, bloqueo de apps al agotarse y bonus de tiempo respondiendo preguntas

## Control parental (Android)

La pestaña "Control parental" de la Zona adulta solo aparece en Android. Permite limitar el tiempo diario de uso de las apps, bloquearlas al agotarse y conceder tiempo extra respondiendo una sesión de 10 preguntas con más de 5 aciertos.

Funcionamiento:

- El servicio de accesibilidad mide el uso de las apps bloqueadas y muestra el overlay de bloqueo cuando se agota el tiempo.
- Mates, las llamadas y el teclado no se bloquean ni consumen tiempo. El launcher se bloquea pero no consume.
- El bonus es de 60 minutos si el tiempo estaba agotado o 30 minutos si no. Caduca al final del día o al reiniciar el tiempo.
- El toggle y el límite diario se aplican al pulsar Guardar.
- El botón "Reiniciar tiempo de hoy" de la zona adulta pone a cero el consumo y el bonus.

Permisos necesarios en el dispositivo:

1. Accesibilidad: Ajustes > Accesibilidad > Control parental de Mates.
2. Dibujar sobre otras apps: Ajustes > Apps > Mates > Dibujar sobre otras apps.
3. Acceso de uso (recomendado): Ajustes > Apps > Acceso especial > Acceso de uso > Mates.
4. Android 13+: en la información de la app, menú de tres puntos > Permitir ajustes restringidos.

La pestaña Control parental incluye un asistente que muestra el estado de cada permiso, abre el ajuste correspondiente y se actualiza al volver a la app.

Los archivos nativos del control parental viven en `src-tauri/gen/android/`. Si se regenera `gen/android` (borrar carpeta + `pnpm android:init`), hay que volver a aplicar las modificaciones de `AndroidManifest.xml`, `strings.xml`, `MainActivity.kt`, `proguard-rules.pro` y los archivos `ParentalBlockService.kt`, `ParentalBridge.kt`, `accessibility_service_config.xml` y `overlay_bloqueo.xml`.

## Arquitectura

```
mates/
├── src/                     # Frontend Svelte + TypeScript
│   ├── main.ts              # Entrypoint
│   ├── App.svelte           # Componente principal (~1100 líneas, sin router)
│   ├── app-state.svelte.ts  # Estado reactivo global
│   └── prototypes.ts        # Extensiones de prototype (toInt, toFloat)
├── src-tauri/               # Backend Rust
│   └── src/
│       ├── lib.rs           # Entrypoint Tauri (~1850 líneas)
│       ├── llm/             # Proveedores de IA
│       │   ├── ollama.rs    # OllamaProvider
│       │   ├── gemini.rs    # GeminiProvider
│       │   ├── openai_compatible.rs  # OpenAICompatibleProvider
│       │   └── common.rs    # Prompts y parsing compartido
│       ├── cloud/           # Sincronización Baserow
│       ├── email.rs         # Email transaccional (Brevo)
│       ├── parental_android.rs  # Puente JNI del control parental Android
│       └── models.rs        # Modelos de datos SQLite
└── specs/                   # Especificaciones detalladas
```

## Comandos

| Comando | Descripción |
|---------|-------------|
| `pnpm dev` | Servidor de desarrollo Vite (puerto 1420) |
| `pnpm build` | Build del frontend (Vite) |
| `pnpm preview` | Preview del build de Vite |
| `pnpm check` | Type-check con svelte-check |
| `pnpm check:watch` | Type-check en modo watch |
| `pnpm tauri` | CLI de Tauri |
| `pnpm tauri:build` | Build de producción (Tauri) |
| `pnpm android:init` | Inicializar proyecto Android |
| `pnpm android:dev` | Servidor de desarrollo Android |
| `pnpm android:build` | Build APK (aarch64) |
| `pnpm android:build:signed` | Build APK firmado |
| `pnpm android:build:all` | Build Android para todas las targets |
| `pnpm version:bump:patch` | Incrementa versión patch (0.1.0 → 0.1.1) |
| `pnpm version:bump:minor` | Incrementa versión minor (0.1.0 → 0.2.0) |

## Licencia

**GPL-3.0**. Puedes usar, modificar y distribuir esta aplicación libremente, pero cualquier modificación derivada debe mantenerse bajo la misma licencia (copyleft).

## IDE recomendado

[VS Code](https://code.visualstudio.com/) + [Svelte](https://marketplace.visualstudio.com/items?itemName=svelte.svelte-vscode) + [Tauri](https://marketplace.visualstudio.com/items?itemName=tauri-apps.tauri-vscode) + [rust-analyzer](https://marketplace.visualstudio.com/items?itemName=rust-lang.rust-analyzer).
