package es.benjamin.mates;

import android.app.Activity;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;
import android.telecom.TelecomManager;

/**
 * Puente entre el codigo nativo Android y Rust.
 *
 * Expone metodos nativos que consultan el estado parental en SQLite y metodos
 * estaticos que Rust invoca para abrir ajustes o leer permisos.
 */
public final class ParentalBridge {
    static {
        System.loadLibrary("mates_lib");
    }

    public static Context appContext;
    public static Activity activity;

    private ParentalBridge() {
    }

    public static native void nativeSetDbPath(String path);

    public static native boolean nativeIsEnabled();

    public static native boolean nativeIsBlocked();

    public static native boolean nativeAddUsage(long seconds);

    public static native boolean nativeIsPackageAllowed(String packageName);

    public static native void nativeSetDialerPackage(String packageName);

    public static native void nativeSetImePackage(String packageName);

    private static ParentalBlockService service;

    /**
     * Registra el servicio de accesibilidad activo.
     *
     * @param current servicio que se acaba de conectar.
     */
    public static void setService(ParentalBlockService current) {
        service = current;
    }

    /**
     * Limpia la referencia al servicio cuando se destruye.
     *
     * @param current servicio que se esta destruyendo.
     */
    public static void clearService(ParentalBlockService current) {
        if (service == current) {
            service = null;
        }
    }

    /**
     * Pide al servicio activo que retire el overlay de inmediato.
     */
    public static void hideOverlayNow() {
        ParentalBlockService current = service;
        if (current != null) {
            current.hideOverlayNow();
        }
    }

    /**
     * Inicializa el contexto y la ruta de SQLite compartida con la app.
     *
     * @param context contexto de actividad o servicio.
     */
    public static void init(Context context) {
        appContext = context.getApplicationContext();
        nativeSetDbPath(appContext.getDataDir().getAbsolutePath() + "/mates.sqlite3");
    }

    /**
     * Indica si el servicio de accesibilidad esta habilitado en ajustes.
     *
     * @return true si el servicio aparece habilitado.
     */
    public static boolean isAccessibilityEnabled() {
        Context context = appContext;
        if (context == null) {
            return false;
        }
        String enabled = Settings.Secure.getString(
            context.getContentResolver(),
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (enabled == null) {
            return false;
        }
        String expected = context.getPackageName() + "/" + ParentalBlockService.class.getName();
        for (String item : enabled.split(":")) {
            if (item.equalsIgnoreCase(expected)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si la app puede dibujar sobre otras apps.
     *
     * @return true si el permiso de overlay esta concedido.
     */
    public static boolean canDrawOverlays() {
        Context context = appContext;
        return context != null && Settings.canDrawOverlays(context);
    }

    /**
     * Indica si la app puede consultar el uso de otras apps.
     *
     * @return true si el acceso de uso esta concedido.
     */
    public static boolean hasUsageAccess() {
        Context context = appContext;
        if (context == null) {
            return false;
        }
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        if (appOps == null) {
            return false;
        }
        int mode;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            mode = appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.getPackageName()
            );
        } else {
            mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.getPackageName()
            );
        }
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    /**
     * En Android 13+ la instalacion por sideload exige permitir ajustes
     * restringidos. Se considera resuelto si el servicio ya esta habilitado.
     *
     * @return true si no aplica o el servicio ya esta activo.
     */
    public static boolean isRestrictedSettingsAllowed() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || isAccessibilityEnabled();
    }

    /**
     * Devuelve el paquete del launcher por defecto.
     *
     * @return paquete del launcher o null.
     */
    public static String getHomePackage() {
        Context context = appContext;
        if (context == null) {
            return null;
        }
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo resolved = context.getPackageManager()
            .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        return resolved != null && resolved.activityInfo != null
            ? resolved.activityInfo.packageName
            : null;
    }

    /**
     * Devuelve el paquete del dialer por defecto.
     *
     * @return paquete del dialer o null.
     */
    public static String getDialerPackage() {
        Context context = appContext;
        if (context == null) {
            return null;
        }
        TelecomManager telecom = (TelecomManager) context.getSystemService(Context.TELECOM_SERVICE);
        return telecom != null ? telecom.getDefaultDialerPackage() : null;
    }

    /**
     * Devuelve el paquete del teclado por defecto.
     *
     * @return paquete del teclado o null.
     */
    public static String getImePackage() {
        Context context = appContext;
        if (context == null) {
            return null;
        }
        String ime = Settings.Secure.getString(
            context.getContentResolver(),
            Settings.Secure.DEFAULT_INPUT_METHOD
        );
        if (ime == null) {
            return null;
        }
        int slash = ime.indexOf('/');
        return slash > 0 ? ime.substring(0, slash) : ime;
    }

    /**
     * Abre la pantalla de ajustes indicada.
     *
     * @param kind accessibility, overlay, usage o restricted.
     */
    public static void openSettings(String kind) {
        Context context = activity != null ? activity : appContext;
        if (context == null) {
            return;
        }
        Intent intent;
        switch (kind) {
            case "overlay":
                intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + context.getPackageName())
                );
                break;
            case "usage":
                intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
                break;
            case "restricted":
                intent = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + context.getPackageName())
                );
                break;
            case "accessibility":
                intent = new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS");
                intent.putExtra(
                    Intent.EXTRA_COMPONENT_NAME,
                    new ComponentName(context, ParentalBlockService.class)
                );
                if (intent.resolveActivity(context.getPackageManager()) == null) {
                    intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                }
                break;
            default:
                intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                break;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (Exception exception) {
            if ("accessibility".equals(kind)) {
                Intent fallback = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(fallback);
            }
        }
    }
}
