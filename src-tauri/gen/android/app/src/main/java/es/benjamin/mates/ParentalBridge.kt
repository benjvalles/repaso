package es.benjamin.mates

import android.app.Activity
import android.app.AppOpsManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager

/**
 * Puente entre el codigo nativo Android y Rust.
 *
 * Expone metodos nativos que consultan el estado parental en SQLite y metodos
 * estaticos que Rust invoca para abrir ajustes o leer permisos.
 */
class ParentalBridge private constructor() {
    companion object {
        init {
            System.loadLibrary("mates_lib")
        }

        @JvmField
        var appContext: Context? = null

        @JvmField
        var activity: Activity? = null

        private var service: ParentalBlockService? = null

        /** Paquetes propios que no se bloquean mientras esten en primer plano. */
        private val foregroundPackages = mutableSetOf<String>()

        /** Numero de actividades en primer plano por paquete. */
        private val resumedCounts = mutableMapOf<String, Int>()

        /** Indica si los callbacks de ciclo de vida ya estan registrados. */
        private var lifecycleRegistered = false

        @JvmStatic
        external fun nativeSetDbPath(path: String)

        @JvmStatic
        external fun nativeIsEnabled(): Boolean

        @JvmStatic
        external fun nativeIsBlocked(): Boolean

        @JvmStatic
        external fun nativeAddUsage(seconds: Long): Boolean

        @JvmStatic
        external fun nativeIsPackageAllowed(packageName: String): Boolean

        @JvmStatic
        external fun nativeSetDialerPackage(packageName: String)

        @JvmStatic
        external fun nativeSetImePackage(packageName: String)

        /**
         * Registra el servicio de accesibilidad activo.
         *
         * @param current servicio que se acaba de conectar.
         */
        @JvmStatic
        fun setService(current: ParentalBlockService) {
            service = current
            foregroundPackage()?.let { current.onForegroundPackage(it) }
        }

        /**
         * Limpia la referencia al servicio cuando se destruye.
         *
         * @param current servicio que se esta destruyendo.
         */
        @JvmStatic
        fun clearService(current: ParentalBlockService) {
            if (service === current) {
                service = null
            }
        }

        /**
         * Pide al servicio activo que retire el overlay de inmediato.
         */
        @JvmStatic
        fun hideOverlayNow() {
            service?.hideOverlayNow()
        }

        /**
         * Registra un paquete propio que no debe bloquearse mientras este en primer plano.
         *
         * Para permitir una app nueva basta con anadir su paquete aqui. El seguimiento
         * del ciclo de vida es automatico para todas las actividades del proceso.
         *
         * @param packageName paquete a permitir en primer plano.
         */
        @JvmStatic
        fun allowForegroundPackage(packageName: String) {
            synchronized(foregroundPackages) { foregroundPackages.add(packageName) }
        }

        /**
         * Devuelve el paquete permitido que tiene una actividad en primer plano.
         *
         * @return paquete en primer plano o null si no hay ninguno.
         */
        @JvmStatic
        fun foregroundPackage(): String? = synchronized(resumedCounts) {
            resumedCounts.keys.firstOrNull()
        }

        /**
         * Indica si un paquete esta permitido en primer plano.
         *
         * @param packageName paquete a comprobar.
         */
        private fun isForegroundAllowed(packageName: String): Boolean =
            synchronized(foregroundPackages) { foregroundPackages.contains(packageName) }

        /**
         * Registra los callbacks que siguen el ciclo de vida de las actividades.
         *
         * Se registran una sola vez y cubren automaticamente cualquier actividad
         * nueva del proceso.
         *
         * @param context contexto de la aplicacion.
         */
        private fun registerLifecycleCallbacks(context: Context) {
            if (lifecycleRegistered) return
            val application = context as? Application ?: return
            lifecycleRegistered = true
            application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    if (!isForegroundAllowed(activity.packageName)) return
                    val becameForeground = synchronized(resumedCounts) {
                        val count = (resumedCounts[activity.packageName] ?: 0) + 1
                        resumedCounts[activity.packageName] = count
                        count == 1
                    }
                    if (becameForeground) service?.onForegroundPackage(activity.packageName)
                }

                override fun onActivityPaused(activity: Activity) {
                    if (!isForegroundAllowed(activity.packageName)) return
                    val wentBackground = synchronized(resumedCounts) {
                        val count = (resumedCounts[activity.packageName] ?: 0) - 1
                        if (count <= 0) {
                            resumedCounts.remove(activity.packageName)
                            true
                        } else {
                            resumedCounts[activity.packageName] = count
                            false
                        }
                    }
                    if (wentBackground) service?.onBackgroundPackage(activity.packageName)
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            })
        }

        /**
         * Inicializa el contexto y la ruta de SQLite compartida con la app.
         *
         * @param context contexto de actividad o servicio.
         */
        @JvmStatic
        fun init(context: Context) {
            val application = context.applicationContext
            appContext = application
            nativeSetDbPath(application.dataDir.absolutePath + "/mates.sqlite3")
            allowForegroundPackage(application.packageName)
            registerLifecycleCallbacks(application)
        }

        /**
         * Indica si el servicio de accesibilidad esta habilitado en ajustes.
         *
         * @return true si el servicio aparece habilitado.
         */
        @JvmStatic
        fun isAccessibilityEnabled(): Boolean {
            val context = appContext ?: return false
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val expected = context.packageName + "/" + ParentalBlockService::class.java.name
            return enabled.split(":").any { it.equals(expected, ignoreCase = true) }
        }

        /**
         * Indica si la app puede dibujar sobre otras apps.
         *
         * @return true si el permiso de overlay esta concedido.
         */
        @JvmStatic
        fun canDrawOverlays(): Boolean {
            val context = appContext ?: return false
            return Settings.canDrawOverlays(context)
        }

        /**
         * Indica si la app puede consultar el uso de otras apps.
         *
         * @return true si el acceso de uso esta concedido.
         */
        @JvmStatic
        fun hasUsageAccess(): Boolean {
            val context = appContext ?: return false
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            return mode == AppOpsManager.MODE_ALLOWED
        }

        /**
         * Comprueba el app-op de ajustes restringidos, que Android 13+ marca al
         * instalar la app fuera de la tienda.
         *
         * @return true si no aplica o el adulto ya permitio los ajustes restringidos.
         */
        @JvmStatic
        fun isRestrictedSettingsAllowed(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return true
            }
            val context = appContext ?: return false
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            return try {
                val mode = appOps.checkOpNoThrow(
                    "android:access_restricted_settings",
                    Process.myUid(),
                    context.packageName
                )
                mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT
            } catch (_: SecurityException) {
                // Android 14+: el op es de lectura restringida y solo el sistema puede
                // leerlo. Si la accesibilidad ya esta activa es que el adulto permitio
                // los ajustes restringidos, porque el sistema lo bloquea en caso contrario.
                isAccessibilityEnabled()
            }
        }

        /**
         * Devuelve el paquete del launcher por defecto.
         *
         * @return paquete del launcher o null.
         */
        @JvmStatic
        fun getHomePackage(): String? {
            val context = appContext ?: return null
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager
                .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            return resolved?.activityInfo?.packageName
        }

        /**
         * Devuelve el paquete del dialer por defecto.
         *
         * @return paquete del dialer o null.
         */
        @JvmStatic
        fun getDialerPackage(): String? {
            val context = appContext ?: return null
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            return telecom?.defaultDialerPackage
        }

        /**
         * Devuelve el paquete del teclado por defecto.
         *
         * @return paquete del teclado o null.
         */
        @JvmStatic
        fun getImePackage(): String? {
            val context = appContext ?: return null
            val ime = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ) ?: return null
            val slash = ime.indexOf('/')
            return if (slash > 0) ime.substring(0, slash) else ime
        }

        /**
         * Abre la pantalla de ajustes indicada.
         *
         * @param kind accessibility, overlay, usage o restricted.
         */
        @JvmStatic
        fun openSettings(kind: String) {
            val context = activity ?: appContext ?: return
            val intent = when (kind) {
                "overlay" -> Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + context.packageName)
                )
                "usage" -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                "restricted" -> Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + context.packageName)
                )
                "accessibility" -> {
                    var target = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
                    target.putExtra(
                        Intent.EXTRA_COMPONENT_NAME,
                        ComponentName(context, ParentalBlockService::class.java)
                    )
                    if (target.resolveActivity(context.packageManager) == null) {
                        target = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    }
                    target
                }
                else -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                if (kind == "accessibility") {
                    val fallback = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                }
            }
        }
    }
}
