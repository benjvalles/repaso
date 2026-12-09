# Especificacion: Control parental (Android)

## Resumen

El control parental es una funcion opcional y exclusiva de Android. El adulto activa un
limite diario de uso desde la Zona adulta. Un `AccessibilityService` mide el tiempo de
las apps no permitidas y, cuando se agota el limite, muestra un overlay de bloqueo sobre
ellas. La app de Mates, las llamadas, el teclado, la interfaz del sistema y LibreLink
(alarmas de glucosa) no se bloquean.

El niño puede ganar tiempo extra completando una sesion de 10 preguntas y acertando mas
de 5. El bonus es de 60 minutos si el tiempo ya estaba agotado y de 30 minutos si no.
El estado se guarda en SQLite y se sincroniza con Baserow mediante `user_config`.

## Alcance

- Solo Android. En escritorio la pestaña no se muestra y las funciones nativas no
  existen.
- El control es global para el dispositivo, no por perfil infantil.
- No incluye horarios, limites por app ni control remoto en tiempo real.
- La sincronizacion publica el estado en la nube, pero no hay una pantalla de padre
  dedicada en otro dispositivo. El adulto lo consulta en la pestaña Control parental.
- El bloqueo se apoya en accesibilidad y en el permiso de dibujar sobre otras apps.

## Actores

- **Adulto**: activa y configura el control, concede permisos, reinicia el tiempo y
  consulta el estado.
- **Niño**: usa el dispositivo, ve el tiempo restante y puede aprobar la sesion de 10
  preguntas para obtener bonus.
- **Android**: ejecuta el servicio de accesibilidad, informa del paquete en primer plano
  y muestra el overlay.
- **Baserow**: almacena las claves parentales dentro de `user_config` cuando hay una
  cuenta de nube verificada.

## Funcionalidad

1. El adulto puede **activar o desactivar** el control parental desde la Zona adulta.
   El cambio se aplica al pulsar Guardar.
2. El adulto puede configurar un **limite diario en minutos**, con presets de 30, 45 y
   60 minutos y un campo personalizado. El toggle y el limite se aplican al pulsar
   Guardar. Al desactivar el control se conserva el ultimo limite valido.
3. El sistema mide el uso de las apps no permitidas mientras el control esta activo.
4. Al llegar a cero, se muestra un **overlay de bloqueo** sobre las apps bloqueadas.
5. El niño puede abrir Mates desde el overlay y responder una **sesion de aprobacion**
   de 10 preguntas.
6. Si acierta mas de 5, se concede **bonus de tiempo**: 60 minutos si estaba agotado,
   30 minutos si aun quedaba tiempo.
7. El bonus se acumula y **no tiene tope diario**.
8. Al cambiar el dia parental (a las 06:00 hora local), el consumo y el bonus se
   reinician de forma perezosa.
9. El adulto puede **reiniciar el tiempo de hoy** (consumo y bonus) desde el panel
   adulto.
10. La pestaña muestra el **estado de los permisos** de accesibilidad, overlay, acceso
    de uso y ajustes restringidos, con botones para abrir cada ajuste.
11. La zona infantil muestra el tiempo restante y, si esta agotado, un aviso para
    aprobar la sesion de 10 preguntas.
12. Las cinco claves parentales se **sincronizan con Baserow** mediante
    `user_config` cuando hay sesion de nube verificada.
13. Mientras una app propia permitida esta en primer plano, el overlay no se muestra
    nunca. El ciclo de vida de las actividades se sigue de forma automática y el
    paquete se puede ampliar con `ParentalBridge.allowForegroundPackage`.

## Criterios de aceptación

- [x] Existe una pestaña "Control parental" en la Zona adulta.
- [x] La pestaña solo se renderiza en Android (`isAndroid`).
- [x] El panel adulto tiene un toggle de activacion.
- [x] El toggle y el limite se aplican al pulsar Guardar.
- [x] Desactivar el control retira el overlay y oculta el aviso de tiempo agotado.
- [x] El limite diario admite 30, 45, 60 y un valor personalizado entre 5 y 1440.
- [x] El panel muestra restante, consumido, bonus, limite y estado
      desactivado/activo/agotado.
- [x] Existe un asistente de permisos con accesibilidad, overlay, acceso de uso y
      ajustes restringidos.
- [x] El asistente abre el ajuste correspondiente y se refresca al volver a la app.
- [x] Existe un boton "Reiniciar tiempo de hoy".
- [x] El reinicio borra consumo y bonus; el restante vuelve al limite diario.
- [x] La zona infantil muestra el tiempo restante en la seleccion de perfil.
- [x] La cabecera de sesion muestra el tiempo restante o "Tiempo agotado".
- [x] El servicio de accesibilidad mide el uso de apps no permitidas.
- [x] El servicio procesa eventos, ticker y overlay en un hilo propio.
- [x] El overlay se muestra sobre apps bloqueadas cuando el tiempo llega a cero.
- [x] Mates, el dialer, el teclado, System UI y LibreLink estan permitidos; el launcher
      se bloquea pero no consume tiempo.
- [x] El overlay incluye un boton para abrir Mates y no muestra contador.
- [x] El bonus se concede con 10 preguntas y mas de 5 aciertos.
- [x] El bonus es de 60 minutos si estaba bloqueado y de 30 si no.
- [x] El bonus se acumula sin tope diario.
- [x] El reset diario es perezoso y usa el dia parental (la fecha local desplazada
      6 horas, con rueda a las 06:00).
- [x] La tabla local `parental_bonus_log` registra las aprobaciones.
- [x] Las cinco claves parentales se sincronizan por `user_config`.
- [x] Hay tests Rust para los bonus de 60, 30 y el rechazo con 5 aciertos.
- [x] `get_parental_config`, `set_parental_config` y `reset_parental_time` exigen Zona
      adulta desbloqueada.
- [x] La deteccion de ajustes restringidos lee el app-op en Android 13 y usa la
      accesibilidad como aproximacion en Android 14+.
- [x] El overlay se retira inmediatamente al reiniciar el tiempo o al conceder un bonus.
- [x] Mates nunca muestra el overlay mientras esta en primer plano.
- [x] Añadir una app propia en primer plano requiere solo registrarla con
      `allowForegroundPackage`; sus actividades se siguen automáticamente.

## Reglas de negocio

1. **Limite diario**: entre 5 y 1440 minutos. Valor por defecto: 60 minutos.
2. **Reset diario**: el dia parental es la fecha local desplazada 6 horas, de modo
   que rueda a las 06:00 y no a medianoche. Al consultar el estado, si
   `parental_state_date` no es el dia parental actual, se ponen a cero
   `used_seconds` y `bonus_seconds`.
3. **Calculo**:
   `remaining = daily_limit_minutes * 60 + bonus_seconds - used_seconds`, con minimo 0.
   `blocked = enabled && remaining == 0`.
4. **Consumo**: solo descuentan tiempo las apps que no estan en la allowlist. Mates,
   dialer, teclado, System UI, LibreLink y launcher no consumen.
5. **Allowlist**: `es.benjamin.mates`, `com.android.systemui`, el dialer por defecto
   (`TelecomManager.getDefaultDialerPackage()`), el teclado por defecto
   (`Settings.Secure.DEFAULT_INPUT_METHOD`) y `com.freestylelibre.app.es` (LibreLink).
   La lista base esta en `ALLOWED_PACKAGES` (`parental_android.rs`); para permitir otra
   app instalada basta con añadir su paquete ahi. El launcher no esta en la allowlist de
   bloqueo, pero se excluye del consumo.
6. **Teclado**: los eventos del IME se ignoran y el IME esta permitido. Mientras el
   teclado esta visible, el servicio pausa el consumo. Al cerrarse, reanuda la medición
   de la app de fondo.
7. **Bloqueo**: el overlay se muestra sobre cualquier paquete que no este permitido
   cuando `blocked` es true. System UI no se bloquea.
8. **Bonus**: solo se concede al terminar una sesión de exactamente 10 preguntas con
   `correct_count > 5` y control activo. Si `blocked` era true, suma 60 minutos; si no,
   30 minutos.
9. **Bonus acumulable**: no hay tope diario. El bonus caduca con el reset diario y con
   el reset manual.
10. **Reset manual**: `reset_parental_time` pone `used_seconds` y `bonus_seconds` a 0.
    El tiempo restante vuelve al limite diario. El log de bonus se conserva para no
    repetir la misma sesion.
11. **Guarda adulta**: `get_parental_config`, `set_parental_config` y
    `reset_parental_time` requieren la Zona adulta desbloqueada. `get_parental_status`
    y `get_parental_permissions` no la requieren; el estado es necesario para la vista
    del niño.
12. **Sin conexion**: el control funciona con SQLite. La sincronizacion con Baserow es
    independiente y no bloquea el bloqueo local.
13. **Sync**: las cinco claves parentales se sincronizan con `user_config` usando
    last-writer-wins por clave. El log de bonus no se sincroniza.
14. **Primer plano propio**: mientras una app propia permitida tiene una actividad
    resumed, el servicio oculta el overlay, pausa el consumo e ignora las ventanas
    transitorias de otros paquetes. El seguimiento usa
    `Application.ActivityLifecycleCallbacks` y el paquete de la app se registra solo
    en `ParentalBridge.init`. Para permitir otra app propia basta con llamar a
    `ParentalBridge.allowForegroundPackage(packageName)`; no hay que tocar el
    servicio.
15. **Activacion y validacion**: el toggle y el limite se aplican al pulsar Guardar.
    El limite solo se valida al activar el control. Al desactivarlo, un limite fuera
    de rango conserva el ultimo valor valido y el guardado se completa. Desactivar
    tambien retira el overlay de inmediato en Android.

## Flujos

### Activacion

1. El adulto desbloquea la Zona adulta y abre "Control parental".
2. Activa el toggle.
3. Configura el limite diario.
4. Pulsa "Guardar".
5. El backend guarda `parental_enabled` y `parental_daily_limit_minutes`.
6. Si hay sesion de nube verificada, el frontend ejecuta `sync_all_data`.
7. Se recarga el panel parental.

### Desactivacion

1. El adulto desmarca el toggle "Activar control parental" y pulsa Guardar.
2. El frontend ejecuta `set_parental_config` con `enabled=false` y conserva el
   limite actual.
3. `set_parental_config` guarda `parental_enabled` y retira el overlay por JNI.
4. El frontend recarga el estado antes de sincronizar, de modo que `blocked` pasa a
   false aunque el tiempo estuviera agotado.
5. La zona infantil deja de mostrar el aviso de tiempo agotado.
6. Si hay sesion de nube verificada, el frontend ejecuta `sync_all_data`.

### Consumo y bloqueo

1. El servicio de accesibilidad recibe cambios de ventana.
2. Identifica el paquete en primer plano.
3. Si el paquete no esta permitido y el control esta activo, suma segundos al consumo.
4. Cada 5 segundos el servicio revisa el estado y actualiza el overlay.
5. Si el tiempo llega a cero, se muestra el overlay sobre la app bloqueada.
6. Si la pantalla se apaga, no se suma tiempo y se oculta el overlay.
7. Si el niño cambia a Mates, el dialer, el teclado, System UI o LibreLink, el overlay
   se oculta.
8. Si Mates (u otra app propia registrada) pasa a primer plano, el ciclo de vida de
   la actividad lo notifica al servicio, que oculta el overlay de inmediato y deja de
   medir hasta que la app vuelve a segundo plano.

### Aprobacion y bonus

1. El niño abre Mates desde el overlay o desde el launcher.
2. Inicia una sesion de 10 preguntas.
3. Al responder la ultima pregunta, `submit_answer` detecta que la sesion termino.
4. Si el control esta activo, `total_questions == 10` y `correct_count > 5`, se concede
   el bonus.
5. El bonus se suma a `parental_state_bonus_seconds`.
6. Se inserta una fila en `parental_bonus_log`.
7. `SessionSummary.bonus_minutes` lee los minutos de esa fila y el resumen de sesion
   muestra el aviso de tiempo extra.
8. El niño vuelve a la zona infantil y el estado se refresca al cambiar de vista.

### Reset manual

1. El adulto pulsa "Reiniciar tiempo de hoy".
2. `reset_parental_time` pone `used_seconds` y `bonus_seconds` a 0.
3. El tiempo restante vuelve al limite diario.
4. `reset_parental_time` llama a `parental_android::hide_overlay`, que invoca
   `ParentalBridge.hideOverlayNow` por JNI y retira el overlay de inmediato.
5. Si hay sesion de nube verificada, el frontend ejecuta `sync_all_data`.

### Permisos

1. El adulto abre el asistente.
2. El panel consulta `get_parental_permissions`.
3. Los pasos obligatorios son accesibilidad y overlay.
4. El acceso de uso es opcional y recomendado.
5. Ajustes restringidos es un paso informativo para Android 13+; se lee el app-op
   `android:access_restricted_settings` del paquete y se considera resuelto si el modo
   es `allow` (o el predeterminado). En Android 14+ el op no es legible por la app y
   se da por resuelto si la accesibilidad ya esta activa.
6. Cada boton llama a `open_parental_settings` con `accessibility`, `overlay`, `usage` o
   `restricted`.
7. El panel refresca permisos cada 2 segundos mientras esta visible, al recuperar foco
   y al cambiar la visibilidad de la pagina.

### Sincronizacion

1. Las claves parentales estan en `SYNCED_SETTING_KEYS`.
2. `sync_all_data` sube las locales mas recientes y descarga las remotas mas recientes.
3. La comparacion es por `updated_at` de cada clave.
4. `parental_bonus_log` no se envía a Baserow.
5. Al guardar la configuración parental se dispara sync si la sesión esta verificada.
6. Al reiniciar el tiempo también se dispara sync si la sesión esta verificada.

## Modelo de datos

### `app_settings`

| Clave | Valor | Descripcion |
|-------|-------|-------------|
| `parental_enabled` | `"true"`/`"false"` | Control activo o desactivado |
| `parental_daily_limit_minutes` | numero | Limite diario en minutos |
| `parental_state_date` | `YYYY-MM-DD` | Dia parental (fecha local - 6 h); rueda a las 06:00 |
| `parental_state_used_seconds` | numero | Segundos consumidos hoy |
| `parental_state_bonus_seconds` | numero | Segundos de bonus acumulados hoy |

Cada escritura actualiza `updated_at` en formato RFC3339 UTC. No hay migracion dedicada:
las claves se crean bajo demanda y la tabla de log se crea con `CREATE TABLE IF NOT
EXISTS`.

### `parental_bonus_log`

```sql
CREATE TABLE IF NOT EXISTS parental_bonus_log (
    id TEXT PRIMARY KEY,
    session_id TEXT NOT NULL,
    minutes INTEGER NOT NULL,
    date TEXT NOT NULL,
    created_at TEXT NOT NULL
);
```

- Solo local. No se sincroniza.
- Se escribe al conceder un bonus.
- No tiene UI de consulta.
- Se borra al ejecutar `reset_local_data`.

### Tipos

```rust
struct ParentalConfig {
    enabled: bool,
    daily_limit_minutes: u32,
    updated_at: String,
}

struct SetParentalConfigRequest {
    enabled: bool,
    daily_limit_minutes: u32,
}

struct ParentalStatus {
    date: String,
    enabled: bool,
    daily_limit_minutes: u32,
    used_seconds: u64,
    bonus_seconds: u64,
    remaining_seconds: u64,
    blocked: bool,
}

struct ParentalPermissions {
    android: bool,
    accessibility: bool,
    overlay: bool,
    usage: bool,
    restricted: bool,
}
```

`ParentalConfig.updated_at` se calcula como el maximo de `updated_at` de
`parental_enabled` y `parental_daily_limit_minutes`; no incluye el estado diario.

## Backend

### Comandos Tauri

| Comando | Firma | Guarda adulta |
|---------|-------|---------------|
| `get_parental_config` | `() -> Result<ParentalConfig, String>` | Si |
| `set_parental_config` | `(request: SetParentalConfigRequest) -> Result<ParentalConfig, String>` | Si |
| `get_parental_status` | `() -> Result<ParentalStatus, String>` | No |
| `reset_parental_time` | `() -> Result<ParentalStatus, String>` | Si |
| `get_parental_permissions` | `() -> Result<ParentalPermissions, String>` | No |
| `open_parental_settings` | `(kind: String) -> Result<(), String>` | No |

- `set_parental_config` valida `5..=1440` solo al activar. Al desactivar conserva el
  ultimo limite valido, guarda `enabled=false` y retira el overlay.
- `open_parental_settings` acepta `accessibility`, `overlay`, `usage` y `restricted`.
- En escritorio, `get_parental_permissions` devuelve todo `false` y
  `open_parental_settings` devuelve error.
- Los comandos de configuracion y estado existen tambien en escritorio y operan sobre
  SQLite, aunque la UI no los use.

### Puente JNI

Funciones exportadas desde Rust y llamadas desde Kotlin:

- `nativeSetDbPath(String)`
- `nativeIsEnabled() -> boolean`
- `nativeIsBlocked() -> boolean`
- `nativeAddUsage(long) -> boolean`
- `nativeIsPackageAllowed(String) -> boolean`
- `nativeSetDialerPackage(String)`
- `nativeSetImePackage(String)`

El puente usa una conexion SQLite propia y estatica. La ruta es
`getDataDir()/mates.sqlite3`, la misma que usa Tauri en Android.

## Android nativo

### Archivos

- `src-tauri/gen/android/app/src/main/java/es/benjamin/mates/ParentalBlockService.kt`
- `src-tauri/gen/android/app/src/main/java/es/benjamin/mates/ParentalBridge.kt`
- `src-tauri/gen/android/app/src/main/java/es/benjamin/mates/MainActivity.kt`
- `src-tauri/gen/android/app/src/main/AndroidManifest.xml`
- `src-tauri/gen/android/app/src/main/res/xml/accessibility_service_config.xml`
- `src-tauri/gen/android/app/src/main/res/layout/overlay_bloqueo.xml`
- `src-tauri/gen/android/app/src/main/res/values/strings.xml`
- `src-tauri/gen/android/app/proguard-rules.pro`

Si se regenera `gen/android` con `pnpm android:init`, hay que volver a aplicar estos
cambios.

### Manifiesto

El servicio se declara con:

- `android:name=".ParentalBlockService"`
- `android:exported="true"`
- `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`
- intent-filter `android.accessibilityservice.AccessibilityService`
- meta-data `android.accessibilityservice` -> `@xml/accessibility_service_config`

Tambien se declaran `SYSTEM_ALERT_WINDOW`, `PACKAGE_USAGE_STATS` y
`QUERY_ALL_PACKAGES`.

### Configuracion de accesibilidad

`accessibility_service_config.xml`:

- `accessibilityEventTypes="typeWindowStateChanged"`
- `accessibilityFeedbackType="feedbackGeneric"`
- `accessibilityFlags="flagDefault"`
- `notificationTimeout="300"`
- `canRetrieveWindowContent="false"`
- `description="@string/accessibility_service_description"`

### Servicio y medicion

- `onAccessibilityEvent` solo acepta `TYPE_WINDOW_STATE_CHANGED`; el evento se copia y
  se procesa en un `HandlerThread` propio, nunca en el hilo principal.
- El hilo de trabajo tambien gestiona el ticker y el overlay, de modo que el hilo
  principal (compartido con el WebView) no ejecuta SQLite ni `WindowManager`.
- Si `event.packageName` es nulo o vacio, obtiene el paquete con
  `UsageStatsManager.queryEvents` (ultimo `MOVE_TO_FOREGROUND` de los ultimos 10
  minutos) y, si no hay eventos, con `queryUsageStats` (ultimos 60 segundos y el mayor
  `lastTimeUsed`).
- Un ticker cada 5000 ms ejecuta la medicion y actualiza el overlay. Si una ventana
  transitoria (System UI, overlay, teclado) dejo desfasado el paquete actual, el ticker
  lo corrige con el mismo `queryEvents`.
- `flushUsage` acota cada intervalo a 10 segundos como maximo.
- No suma ni muestra overlay si la pantalla esta apagada o el keyguard esta puesto, si
  el control esta desactivado o si ya esta bloqueado. El estado se cachea y se recarga
  en cada tick y al cambiar de app.
- Ignora Mates, System UI, launcher, dialer y paquetes permitidos.
- `switchTo` no hace nada si el paquete no ha cambiado.
- Al conectar el servicio se siembra el paquete en primer plano para que el ticker
  mida aunque no llegue ningun evento de cambio de ventana.
- `ParentalBridge.init` registra una vez `Application.ActivityLifecycleCallbacks` y
  añade el paquete de la app al registro de primer plano. `onActivityResumed` y
  `onActivityPaused` mantienen un contador por paquete, de modo que cualquier actividad
  nueva queda cubierta sin tocar el servicio.
- Mientras haya una app propia permitida en primer plano, `tick` y `handleEvent` fuerzan
  `currentPackage` al paquete propio, actualizan `lastTick`, refrescan el estado
  cacheado, ocultan el overlay y no evaluan ni suman consumo. `onForegroundPackage` y
  `onBackgroundPackage` tambien refrescan el estado. `evaluate` y `flushUsage` aplican
  la misma comprobación.
- `onForegroundPackage` vacia el consumo pendiente del paquete anterior, fija el paquete
  propio y oculta el overlay. `onBackgroundPackage` limpia el paquete actual para que el
  siguiente tick o evento mida la app que este delante.
- Para permitir una app propia nueva en primer plano basta con llamar a
  `ParentalBridge.allowForegroundPackage`; no hay que añadir condiciones al servicio.
- Mientras el IME esta visible, `imeVisible` pausa `flushUsage`; al volver a una ventana
  no-IME se reanuda la medicion.
- Los eventos de `TYPE_WINDOW_STATE_CHANGED` del paquete propio se ignoran: el paso a
  primer plano lo decide el ciclo de vida de la actividad, no el evento del overlay.
- Al abrir Mates desde el overlay, se suprime el overlay durante 4 segundos.
- `reset_parental_time`, `set_parental_config` con `enabled=false` y un bonus concedido
  llaman a `hideOverlayNow` por JNI para retirar el overlay sin esperar al ticker.
- La conexion del puente JNI y la de la app usan el journal por defecto de SQLite con
  `busy_timeout` de 3 segundos; el servicio no escribe en cada evento.

### Overlay

- `LinearLayout` a pantalla completa, fondo `#0F172A`, texto claro.
- Vista raiz clickable y focusable para consumir toques.
- `TYPE_APPLICATION_OVERLAY` en Android O o superior; `TYPE_PHONE` en versiones
  anteriores.
- `FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN`, `PixelFormat.TRANSLUCENT`.
- `Gravity.TOP | Gravity.START`.
- Comprueba `Settings.canDrawOverlays` antes de mostrarse.
- Contenido: imagen vectorial de cara triste (`ic_parental_sad`), titulo, mensaje y
  boton "Pedir mas tiempo".
- Sin contador.
- Se oculta si una app propia esta en primer plano, si el paquete esta permitido, si no
  esta bloqueado, si la pantalla se apaga o si el servicio se destruye.

### Permisos

- Accesibilidad: `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`.
- Overlay: `Settings.canDrawOverlays`.
- Acceso de uso: `AppOpsManager` con `OPSTR_GET_USAGE_STATS`.
- Ajustes restringidos: app-op `android:access_restricted_settings` del paquete con
  `checkOpNoThrow`; `MODE_ALLOWED` o `MODE_DEFAULT` cuenta como resuelto. En Android
  anterior a 13 no aplica y se da por resuelto. En Android 14+ el op declara
  `restrictRead`, la lectura lanza `SecurityException` y se vuelve a la accesibilidad.
- `openSettings`:
  - `accessibility`: `ACTION_ACCESSIBILITY_DETAILS_SETTINGS` con componente y fallback
    a `ACTION_ACCESSIBILITY_SETTINGS`.
  - `overlay`: `ACTION_MANAGE_OVERLAY_PERMISSION`.
  - `usage`: `ACTION_USAGE_ACCESS_SETTINGS`.
  - `restricted`: `ACTION_APPLICATION_DETAILS_SETTINGS`.

### Ciclo de vida

- `MainActivity` inicializa el puente y guarda la activity actual.
- `ParentalBridge.init` registra `Application.ActivityLifecycleCallbacks` una sola vez.
  `onActivityResumed` y `onActivityPaused` mantienen el registro de apps propias en
  primer plano. Cualquier actividad nueva del proceso queda cubierta automaticamente.
- Para permitir otra app propia en primer plano se llama a
  `ParentalBridge.allowForegroundPackage(packageName)`; el paquete de la app se registra
  automaticamente en cada `init`.
- `MainActivity.onBackPressed` manda la tarea a segundo plano con `moveTaskToBack(true)`.
  Destruir la actividad con atras provoca un abort nativo
  (`FORTIFY: pthread_mutex_lock called on a destroyed mutex`), reinicia el proceso y deja
  sin medir los segundos que tarda el servicio en reconectarse.
- `ParentalBlockService.onCreate` y `onServiceConnected` inicializan el puente.
- `onDestroy` quita el overlay y cancela el ticker.
- `proguard-rules.pro` conserva `ParentalBridge` y `ParentalBlockService`.
- `jni = "0.21"` solo se compila para Android.

## Frontend

### Pestaña

- `AdultPanelView.svelte` anade "Control parental" al final, solo si `isAndroid`.
- `isAndroid` se detecta con `navigator.userAgent.includes("Android")`.
- En escritorio la pestaña no se monta.

### Panel adulto

`ParentalTab.svelte` incluye:

- Asistente de permisos con 4 pasos y estados "Concedido", "Pendiente", "Opcional" y
  "Revisar". "Ajustes restringidos" aparece primero para Android 13+.
- Toggle de activacion. El toggle y el limite se aplican al pulsar Guardar.
- Campo numerico con `min=5` y `max=1440`.
- Presets 30, 45 y 60.
- Boton Guardar.
- Boton Reiniciar tiempo de hoy.
- Tarjeta de estado con restante, consumido, bonus, limite y texto de estado.

El intervalo de 2 segundos recarga permisos y reintenta el estado solo si aun no se ha
cargado. El estado se recarga al montar, al guardar, al reiniciar y al recuperar el foco
o la visibilidad de la pagina. Un fallo de carga conserva el ultimo estado conocido en
lugar de vaciar la tarjeta.

### Zona infantil

- `ChildSelectView` muestra un banner si `parentalStatus.enabled`.
- Si esta bloqueado: "Tiempo agotado" y explicacion de las 10 preguntas.
- Si no: tiempo restante.
- `ChildSessionView` muestra el tiempo restante en la cabecera. Si esta bloqueado,
  muestra "Tiempo agotado" y un aviso para responder 10 preguntas y acertar mas de 5.
- `App.svelte` recarga el estado al entrar en `child_select` o `child_session`, al
  recuperar el foco y al volver a la app con `visibilitychange`.
- `ChildSummaryView` muestra un banner de bonus cuando `SessionSummary.bonus_minutes` es
  mayor que 0.
- No hay polling ni cuenta atras.

## Sincronizacion

- Las cinco claves estan en `SYNCED_SETTING_KEYS`: 4 de LLM y 5 parentales.
- `read_local_app_settings` y el filtro de filas remotas solo aceptan esas claves.
- `sync_config_table` hace upload y download con LWW por `updated_at`.
- `parental_bonus_log` no se sincroniza.
- Al guardar la configuracion parental o reiniciar el tiempo se ejecuta `sync_all_data`
  si hay sesion verificada.
- El estado diario se sincroniza por claves sueltas, no como entidad. En una cuenta
  compartida entre dispositivos, el LWW por clave puede mezclar dias o consumo.

## Tests

- `concede_una_hora_si_el_tiempo_esta_agotado`.
- `concede_media_hora_si_queda_tiempo`.
- `no_concede_bonus_con_cinco_aciertos`.
- `no_concede_bonus_dos_veces_para_la_misma_sesion`.
- `reinicia_consumo_y_bonus_al_cambiar_el_dia_parental`.
- `mantiene_el_estado_mientras_dure_el_mismo_dia_parental`.
- `desactivar_quita_el_bloqueo_aunque_el_tiempo_este_agotado`.
- `no_suma_consumo_si_el_control_esta_desactivado`.
- `reiniciar_tiempo_borra_consumo_y_bonus`.

No hay tests de allowlist, permisos, comandos ni UI.

## Limitaciones conocidas

1. En Android 14+ el app-op de ajustes restringidos no es legible por la app
   (`restrictRead`); se infiere desde la accesibilidad.
2. No hay una vista o rol de padre dedicado en otro dispositivo; solo se sincronizan las
   claves.
3. Los comandos de configuracion y estado existen tambien en escritorio.
4. El estado diario se sincroniza por claves sueltas con LWW.
5. `ParentalConfig.updated_at` solo refleja las claves de configuracion, no el estado.
6. El registro de primer plano cubre actividades del proceso de la app. Para permitir
   otra app instalada se anade su paquete a `ALLOWED_PACKAGES` en
   `parental_android.rs`.

## Dependencias

- Android con `minSdk 24` y `targetSdk 36`.
- Permiso de accesibilidad.
- Permiso `SYSTEM_ALERT_WINDOW`.
- Acceso de uso opcional y recomendado.
- En Android 13+ con instalacion manual, permitir ajustes restringidos.
- SQLite local.
- Baserow y `user_config` para la sincronizacion.
- Dependencia Rust `jni` solo en Android.

## Definicion de Done

- [x] Codigo backend y frontend implementado.
- [x] Pestana visible solo en Android.
- [x] Toggle, limite, presets y campo personalizado.
- [x] Estado de tiempo y bloqueo.
- [x] La tarjeta de estado se actualiza al volver a la app.
- [x] Asistente de permisos.
- [x] Boton de reinicio.
- [x] Servicio de accesibilidad y overlay.
- [x] Allowlist de Mates, dialer, teclado, System UI y LibreLink.
- [x] Launcher bloqueado pero no contabilizado.
- [x] Bonus de 60/30 minutos con 10 preguntas y mas de 5 aciertos.
- [x] Reset diario perezoso con rueda a las 06:00 hora local.
- [x] Tabla `parental_bonus_log`.
- [x] Sync de las cinco claves por `user_config`.
- [x] Tests Rust del bonus, incluida la deduplicacion por sesion.
- [x] `get_parental_config`, `set_parental_config` y `reset_parental_time` exigen Zona
      adulta.
- [x] El teclado pausa el consumo mientras esta visible.
- [x] La sesion bloqueada muestra el aviso de las 10 preguntas.
- [x] `reset_local_data` borra `parental_bonus_log`.
- [x] El overlay se retira de inmediato al reiniciar el tiempo, al desactivar el control
      o al conceder un bonus.
- [x] La vista del niño refresca el estado al volver a la app.
- [x] El bonus y el log se escriben en una transaccion.
- [x] Pruebas manuales de bloqueo, permisos y sincronizacion en dispositivo real.
- [x] Deteccion de ajustes restringidos (app-op en Android 13, accesibilidad en 14+).
- [x] Desactivar el control retira el overlay y oculta el aviso de tiempo agotado.
