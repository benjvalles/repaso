//! Puente JNI entre el servicio de accesibilidad Android y el estado parental.
//!
//! Kotlin llama a las funciones `native*` para consultar el bloqueo y reportar
//! consumo. Rust llama a los metodos estaticos de `ParentalBridge` para abrir
//! ajustes y leer permisos.

use std::path::PathBuf;
use std::sync::{Mutex, OnceLock};
use std::time::Duration;

use jni::objects::{GlobalRef, JClass, JString, JValue};
use jni::sys::{jboolean, jlong, JNI_FALSE, JNI_TRUE};
use jni::{JNIEnv, JavaVM};
use rusqlite::Connection;

use crate::helpers::{
    add_parental_usage_seconds, load_parental_config, load_parental_status,
};
use crate::models::ParentalPermissions;

/// Paquete de la propia app: nunca se bloquea ni consume tiempo.
const APP_PACKAGE: &str = "es.benjamin.mates";
/// Paquete de la interfaz del sistema: no se bloquea ni consume tiempo.
const SYSTEM_UI_PACKAGE: &str = "com.android.systemui";
/// LibreLink: app de alarmas de glucosa, no debe bloquearse ni consumir tiempo.
const LIBRELINK_PACKAGE: &str = "com.freestylelibre.app.es";
/// Paquetes permitidos siempre. Para permitir otra app instalada, añade su paquete aquí.
const ALLOWED_PACKAGES: &[&str] = &[APP_PACKAGE, SYSTEM_UI_PACKAGE, LIBRELINK_PACKAGE];
/// Ruta de la base de datos SQLite compartida con la app.
static DB_PATH: OnceLock<PathBuf> = OnceLock::new();
/// JVM cacheada para llamar a Kotlin desde comandos Tauri.
static JAVA_VM: OnceLock<JavaVM> = OnceLock::new();
/// Referencia global a `ParentalBridge`.
static BRIDGE_CLASS: OnceLock<GlobalRef> = OnceLock::new();
/// Paquete del dialer por defecto, enviado por el servicio.
static DIALER_PACKAGE: Mutex<Option<String>> = Mutex::new(None);
/// Paquete del teclado por defecto, enviado por el servicio.
static IME_PACKAGE: Mutex<Option<String>> = Mutex::new(None);
/// Conexion SQLite propia del puente JNI.
static JNI_DB: Mutex<Option<Connection>> = Mutex::new(None);

/// Guarda la ruta de SQLite que usaran las llamadas JNI.
///
/// # Argumentos
///
/// * `path` - Ruta absoluta del archivo SQLite.
pub fn set_db_path(path: String) {
    let _ = DB_PATH.set(PathBuf::from(path));
}

/// Devuelve el estado de los permisos Android consultando a Kotlin.
///
/// # Retorna
///
/// Estructura con el estado de accesibilidad, overlay, acceso de uso y ajustes restringidos.
pub fn permissions() -> ParentalPermissions {
    ParentalPermissions {
        android: true,
        accessibility: bridge_bool("isAccessibilityEnabled").unwrap_or(false),
        overlay: bridge_bool("canDrawOverlays").unwrap_or(false),
        usage: bridge_bool("hasUsageAccess").unwrap_or(false),
        restricted: bridge_bool("isRestrictedSettingsAllowed").unwrap_or(false),
    }
}

/// Abre la pantalla de ajustes indicada.
///
/// # Argumentos
///
/// * `kind` - `accessibility`, `overlay`, `usage` o `restricted`.
///
/// # Retorna
///
/// * `Ok(())` si se lanzo la pantalla de ajustes.
/// * `Err(String)` si no se pudo invocar a Kotlin.
pub fn open_settings(kind: &str) -> Result<(), String> {
    let vm = JAVA_VM.get().ok_or("JNI no inicializado")?;
    let class = BRIDGE_CLASS.get().ok_or("Clase puente no inicializada")?;
    let mut env = vm.attach_current_thread().map_err(|err| format!("JNI: {err}"))?;
    let kind = env.new_string(kind).map_err(|err| format!("JNI: {err}"))?;
    env.call_static_method(
        class,
        "openSettings",
        "(Ljava/lang/String;)V",
        &[JValue::Object(&kind)],
    )
    .map_err(|err| format!("JNI openSettings: {err}"))?;
    Ok(())
}

/// Pide al servicio de accesibilidad que retire el overlay inmediatamente.
///
/// # Retorna
///
/// * `Ok(())` si se pudo invocar a Kotlin.
/// * `Err(String)` si no se pudo invocar a Kotlin.
pub fn hide_overlay() -> Result<(), String> {
    let vm = JAVA_VM.get().ok_or("JNI no inicializado")?;
    let class = BRIDGE_CLASS.get().ok_or("Clase puente no inicializada")?;
    let mut env = vm.attach_current_thread().map_err(|err| format!("JNI: {err}"))?;
    env.call_static_method(class, "hideOverlayNow", "()V", &[])
        .map_err(|err| format!("JNI hideOverlayNow: {err}"))?;
    Ok(())
}

/// Ejecuta una operacion con la conexion SQLite del puente.
fn with_db<T>(operation: impl FnOnce(&Connection) -> Result<T, String>) -> Result<T, String> {
    let path = DB_PATH.get().ok_or("Ruta de SQLite no inicializada")?;
    let mut guard = JNI_DB.lock().map_err(|_| "SQLite bloqueada")?;
    if guard.is_none() {
        let connection =
            Connection::open(path).map_err(|err| format!("No se pudo abrir SQLite: {err}"))?;
        connection
            .busy_timeout(Duration::from_secs(3))
            .map_err(|err| format!("No se pudo configurar SQLite: {err}"))?;
        *guard = Some(connection);
    }
    operation(guard.as_ref().expect("conexion recien inicializada"))
}

/// Cachea la JVM y la clase del puente durante una llamada nativa.
fn cache_bridge(env: &mut JNIEnv, class: &JClass) {
    if JAVA_VM.get().is_none() {
        if let Ok(vm) = env.get_java_vm() {
            let _ = JAVA_VM.set(vm);
        }
    }
    if BRIDGE_CLASS.get().is_none() {
        if let Ok(global) = env.new_global_ref(class) {
            let _ = BRIDGE_CLASS.set(global);
        }
    }
}

/// Invoca un metodo estatico booleano de `ParentalBridge`.
fn bridge_bool(method: &str) -> Result<bool, String> {
    let vm = JAVA_VM.get().ok_or("JNI no inicializado")?;
    let class = BRIDGE_CLASS.get().ok_or("Clase puente no inicializada")?;
    let mut env = vm.attach_current_thread().map_err(|err| format!("JNI: {err}"))?;
    env.call_static_method(class, method, "()Z", &[])
        .and_then(|value| value.z())
        .map_err(|err| format!("JNI {method}: {err}"))
}

/// Comprueba si un paquete esta permitido (propia app, dialer, teclado o interfaz del sistema).
fn package_allowed(package: &str) -> bool {
    if package.is_empty() || ALLOWED_PACKAGES.contains(&package) {
        return true;
    }
    let dialer = DIALER_PACKAGE.lock().ok().and_then(|value| value.clone());
    if dialer.as_deref() == Some(package) {
        return true;
    }
    let ime = IME_PACKAGE.lock().ok().and_then(|value| value.clone());
    ime.as_deref() == Some(package)
}

/// Convierte un booleano Rust al tipo JNI.
fn jni_bool(value: bool) -> jboolean {
    if value { JNI_TRUE } else { JNI_FALSE }
}

/// Inicializa la ruta de SQLite desde Android.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeSetDbPath(
    mut env: JNIEnv,
    class: JClass,
    path: JString,
) {
    cache_bridge(&mut env, &class);
    if let Ok(value) = env.get_string(&path) {
        set_db_path(value.to_string_lossy().into_owned());
    }
}

/// Indica si el control parental esta activo.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeIsEnabled(
    mut env: JNIEnv,
    class: JClass,
) -> jboolean {
    cache_bridge(&mut env, &class);
    let enabled = with_db(|db| load_parental_config(db).map(|config| config.enabled))
        .unwrap_or(false);
    jni_bool(enabled)
}

/// Indica si el tiempo esta agotado y hay que mostrar el bloqueo.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeIsBlocked(
    mut env: JNIEnv,
    class: JClass,
) -> jboolean {
    cache_bridge(&mut env, &class);
    let blocked =
        with_db(|db| load_parental_status(db).map(|status| status.blocked)).unwrap_or(false);
    jni_bool(blocked)
}

/// Suma segundos de uso y devuelve si el tiempo quedo agotado.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeAddUsage(
    mut env: JNIEnv,
    class: JClass,
    seconds: jlong,
) -> jboolean {
    cache_bridge(&mut env, &class);
    let blocked = with_db(|db| {
        add_parental_usage_seconds(db, seconds.max(0) as u64)?;
        load_parental_status(db).map(|status| status.blocked)
    })
    .unwrap_or(false);
    jni_bool(blocked)
}

/// Indica si un paquete esta en la allowlist parental.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeIsPackageAllowed(
    mut env: JNIEnv,
    class: JClass,
    package: JString,
) -> jboolean {
    cache_bridge(&mut env, &class);
    let allowed = env
        .get_string(&package)
        .map(|value| package_allowed(&value.to_string_lossy()))
        .unwrap_or(false);
    jni_bool(allowed)
}

/// Registra el paquete del dialer por defecto del dispositivo.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeSetDialerPackage(
    mut env: JNIEnv,
    class: JClass,
    package: JString,
) {
    cache_bridge(&mut env, &class);
    if let Ok(value) = env.get_string(&package) {
        if let Ok(mut guard) = DIALER_PACKAGE.lock() {
            *guard = Some(value.to_string_lossy().into_owned());
        }
    }
}

/// Registra el paquete del teclado por defecto del dispositivo.
#[no_mangle]
pub extern "system" fn Java_es_benjamin_mates_ParentalBridge_nativeSetImePackage(
    mut env: JNIEnv,
    class: JClass,
    package: JString,
) {
    cache_bridge(&mut env, &class);
    if let Ok(value) = env.get_string(&package) {
        if let Ok(mut guard) = IME_PACKAGE.lock() {
            *guard = Some(value.to_string_lossy().into_owned());
        }
    }
}
